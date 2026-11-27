package com.phungvanlong.trektoeic.ai.generation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.phungvanlong.trektoeic.ai.exception.InvalidLlmResponseException;
import com.phungvanlong.trektoeic.ai.exception.LlmProviderException;
import com.phungvanlong.trektoeic.ai.exception.LlmProviderTimeoutException;
import com.phungvanlong.trektoeic.ai.context.CitationBuilder;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.orchestration.ConversationRequestRouter;
import dev.langchain4j.exception.HttpException;
import dev.langchain4j.exception.TimeoutException;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.openai.OpenAiChatModel;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.text.Normalizer;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class AnswerGenerator {
    private static final Logger log = LoggerFactory.getLogger(AnswerGenerator.class);
    private static final Pattern JSON_FENCE = Pattern.compile("(?is)^\\s*```(?:json)?\\s*(.*?)\\s*```\\s*$");
    private static final int MAX_LOGGED_RESPONSE_CHARS = 20_000;
    private static final Pattern ANSWER_ONLY_REQUEST = Pattern.compile(
            "(?iu).*(?:dap an(?: dung)? la gi|what(?:'s| is) the (?:correct )?answer|"
                    + "which (?:option|answer) is correct).*" );
    private static final Pattern EXPLANATION_REQUEST = Pattern.compile(
            "(?iu).*(?:tai sao|vi sao|giai thich|explain|why|analyze|analysis).*" );
    private final OpenAiChatModel muse;
    private final ObjectMapper json;
    private final String modelName;

    public AnswerGenerator(@Qualifier("museStandard") OpenAiChatModel muse, ObjectMapper json, Environment env) {
        this.muse = muse;
        this.json = json;
        this.modelName = env.getProperty("muse.api.model", "unknown");
    }

    public Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> context) {
        return generate(question, history, context, null);
    }

    public Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> context,
                                                   ConversationRequestRouter.Plan plan) {
        Map<String, Object> input = new java.util.HashMap<>();
        input.put("question", question);
        input.put("history", history);
        input.put("sources", context);
        input.put("requestType", plan == null ? "NEW_REQUEST" : plan.type().name());
        input.put("targetOptions", plan == null ? List.of() : plan.targetOptions());
        boolean answerOnly = isAnswerOnlyRequest(question);
        input.put("responseMode", answerOnly ? "ANSWER_ONLY" : "FULL_EXPLANATION");
        boolean focusedFollowUp = plan != null
                && plan.type() == ConversationRequestRouter.Type.CONTEXT_FOLLOW_UP;
        JsonNode draft = call("answer_generation",
                PromptManager.generationPrompt(answerOnly, focusedFollowUp), input);
        if (!draft.path("claims").isArray() || draft.path("explanation").isMissingNode()) {
            throw new InvalidLlmResponseException("Muse generation response did not match the expected contract");
        }
        List<CitationBuilder.Claim> claims = json.convertValue(draft.path("claims"),
                new TypeReference<List<CitationBuilder.Claim>>() {});
        claims = claims.stream().filter(claim -> claim.text() != null && !claim.text().isBlank())
                .map(claim -> new CitationBuilder.Claim(claim.text(), claim.citations() == null ? List.of()
                        : claim.citations().stream().filter(citation -> citation != null
                                && context.stream().anyMatch(hit -> hit.source().chunkId() == citation.chunkId()))
                                .toList()))
                .limit(12).toList();
        if (claims.isEmpty()) return Optional.empty();
        JsonNode explanationNode = draft.path("explanation");
        AnswerExplanation explanation = null;
        if (!explanationNode.isMissingNode() && !explanationNode.isNull()) {
            try {
                explanation = json.treeToValue(explanationNode, AnswerExplanation.class);
                explanation = keepRetrievedEvidenceOnly(explanation, context);
            } catch (JsonProcessingException ex) {
                log.warn("Muse returned an invalid structured explanation; returning answer text only", ex);
            }
        }
        return Optional.of(CitationBuilder.build(claims, context, explanation));
    }

    private static AnswerExplanation keepRetrievedEvidenceOnly(AnswerExplanation explanation,
                                                                List<VectorStore.Hit> context) {
        if (explanation == null) return null;
        var chunkIds = context.stream().map(hit -> hit.source().chunkId()).collect(java.util.stream.Collectors.toSet());
        var correct = explanation.correctExplanation();
        if (correct != null) {
            correct = new AnswerExplanation.ExplanationDetail(correct.text(), correct.translation(),
                    safeEvidence(correct.evidence(), chunkIds));
        }
        var options = explanation.optionAnalysis() == null ? List.<AnswerExplanation.OptionAnalysis>of()
                : explanation.optionAnalysis().stream().filter(java.util.Objects::nonNull).map(option ->
                    new AnswerExplanation.OptionAnalysis(option.option(), option.optionText(), option.isCorrect(),
                            option.errorType(), option.explanation(), option.translation(),
                            safeEvidence(option.evidence(), chunkIds))).toList();
        return new AnswerExplanation(explanation.questionNumber(), explanation.correctAnswer(), correct, options,
                explanation.sourceLimitations());
    }

    private static List<AnswerExplanation.Evidence> safeEvidence(List<AnswerExplanation.Evidence> evidence,
                                                                   java.util.Set<Long> chunkIds) {
        if (evidence == null) return List.of();
        return evidence.stream().filter(item -> item != null && chunkIds.contains(item.chunkId())).toList();
    }

    public RagAssistant.Answer generateGeneral(String question, String history) {
        JsonNode response = call("general_chat", PromptManager.GENERAL_CHAT,
                Map.of("question", question, "history", history));
        JsonNode answer = response.path("answer");
        if (!answer.isTextual() || answer.asText().isBlank() || answer.asText().length() > 4000) {
            throw new InvalidLlmResponseException("Muse general-chat response did not match the expected contract");
        }
        return new RagAssistant.Answer(answer.asText().strip(), List.of());
    }

    private static boolean isAnswerOnlyRequest(String question) {
        String normalized = Normalizer.normalize(question, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('\u0111', 'd').replace('\u0110', 'D');
        return ANSWER_ONLY_REQUEST.matcher(normalized).matches()
                && !EXPLANATION_REQUEST.matcher(normalized).matches();
    }

    private JsonNode call(String task, String prompt, Object data) {
        String payload;
        try {
            payload = json.writeValueAsString(data);
        } catch (JsonProcessingException ex) {
            throw new InvalidLlmResponseException("Could not encode LLM request", ex);
        }
        String raw;
        long startedAt = System.nanoTime();
        String correlationId = UUID.randomUUID().toString();
        try {
            raw = muse.chat(List.of(SystemMessage.from(prompt), UserMessage.from(payload)))
                    .aiMessage().text();
        } catch (Exception ex) {
            long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000;
            Throwable rootCause = rootCause(ex);
            Integer httpStatus = httpStatus(ex);
            log.error("Muse request failed. task={}, model={}, elapsedMs={}, correlationId={}, httpStatus={}, "
                            + "exception={}, rootCause={}", task, modelName, elapsedMs, correlationId, httpStatus,
                    ex.getClass().getSimpleName(), rootCause.getClass().getSimpleName(), ex);
            if (isTimeout(ex)) {
                throw new LlmProviderTimeoutException("Muse provider timed out", ex);
            }
            throw new LlmProviderException("Muse provider failed to generate an answer", ex);
        }
        long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000;
        String loggedResponse = raw == null ? "<null>" : raw.substring(0,
                Math.min(raw.length(), MAX_LOGGED_RESPONSE_CHARS));
        boolean truncated = raw != null && raw.length() > MAX_LOGGED_RESPONSE_CHARS;
        log.debug("Muse response received. task={}, model={}, elapsedMs={}, correlationId={}, responseLength={}, "
                        + "truncated={}, response={}", task, modelName, elapsedMs, correlationId,
                raw == null ? -1 : raw.length(), truncated, loggedResponse);
        if (raw == null || raw.isBlank() || raw.length() > 50_000) {
            log.warn("Muse returned an invalid response. task={}, model={}, elapsedMs={}, correlationId={}, responseLength={}",
                    task, modelName, elapsedMs, correlationId, raw == null ? -1 : raw.length());
            throw new InvalidLlmResponseException("Muse returned an empty or oversized response");
        }
        String candidate = extractJsonObject(raw);
        if (candidate == null) {
            log.warn("Muse response contained no complete JSON object. task={}, model={}, elapsedMs={}, correlationId={}, responseLength={}",
                    task, modelName, elapsedMs, correlationId, raw.length());
            throw new InvalidLlmResponseException("Muse response contained no complete JSON object");
        }
        try {
            JsonNode response = json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(candidate);
            if (response == null || !response.isObject()) {
                throw new InvalidLlmResponseException("Muse response was not a JSON object");
            }
            return response;
        } catch (JsonProcessingException ex) {
            int line = ex.getLocation() == null ? -1 : ex.getLocation().getLineNr();
            int column = ex.getLocation() == null ? -1 : ex.getLocation().getColumnNr();
            log.warn("Muse returned malformed JSON. task={}, model={}, elapsedMs={}, correlationId={}, responseLength={}, line={}, column={}, parserError={}",
                    task, modelName, elapsedMs, correlationId, raw.length(), line, column,
                    ex.getClass().getSimpleName(), ex);
            throw new InvalidLlmResponseException("Muse returned malformed JSON", ex);
        }
    }

    private static String extractJsonObject(String raw) {
        var fence = JSON_FENCE.matcher(raw);
        String text = fence.matches() ? fence.group(1).strip() : raw.strip();
        int start = text.indexOf('{');
        if (start < 0) return null;

        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char current = text.charAt(i);
            if (inString) {
                if (escaped) escaped = false;
                else if (current == '\\') escaped = true;
                else if (current == '"') inString = false;
                continue;
            }
            if (current == '"') inString = true;
            else if (current == '{') depth++;
            else if (current == '}' && --depth == 0) return text.substring(start, i + 1);
        }
        return null;
    }

    private static boolean isTimeout(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof TimeoutException || current instanceof java.util.concurrent.TimeoutException
                    || current instanceof SocketTimeoutException || current instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }

    private static Integer httpStatus(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof HttpException httpException) return httpException.statusCode();
        }
        return null;
    }

    private static Throwable rootCause(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null && current.getCause() != current) current = current.getCause();
        return current;
    }
}
