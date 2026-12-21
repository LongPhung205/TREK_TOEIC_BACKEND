package com.phungvanlong.trektoeic.ai.generation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.ai.exception.InvalidLlmResponseException;
import com.phungvanlong.trektoeic.ai.exception.LlmProviderException;
import com.phungvanlong.trektoeic.ai.exception.LlmProviderTimeoutException;
import com.phungvanlong.trektoeic.ai.context.CitationBuilder;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextState;
import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.orchestration.ConversationRequestRouter;
import com.phungvanlong.trektoeic.ai.orchestration.ConversationIntent;
import com.phungvanlong.trektoeic.ai.orchestration.OptionReferenceResolver;
import dev.langchain4j.exception.HttpException;
import dev.langchain4j.exception.TimeoutException;
import java.text.Normalizer;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.regex.Pattern;
import java.util.function.Function;
import java.util.stream.Collectors;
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
    private static final int MAX_LOGGED_RESPONSE_CHARS = 20_000;
    private static final int MAX_LOGGED_REQUEST_CHARS = 20_000;
    private static final Pattern ANSWER_ONLY_REQUEST = Pattern.compile(
            "(?iu).*(?:dap an(?: dung)? la gi|what(?:'s| is) the (?:correct )?answer|"
                    + "which (?:option|answer) is correct).*" );
    private static final Pattern EXPLANATION_REQUEST = Pattern.compile(
            "(?iu).*(?:tai sao|vi sao|giai thich|explain|why|analyze|analysis).*" );
    private final MuseAiService muse;
    private final ObjectMapper json;
    private final String modelName;

    public AnswerGenerator(@Qualifier("museAiService") MuseAiService muse,
                           ObjectMapper json, Environment env) {
        this.muse = muse;
        this.json = json;
        this.modelName = env.getProperty("muse.api.model", "unknown");
    }

    public Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> context) {
        return generate(question, history, context, null);
    }

    public Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> context,
                                                   ConversationRequestRouter.Plan plan) {
        return generate(question, history, context, plan, null);
    }

    public Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> context,
                                                   ConversationRequestRouter.Plan plan,
                                                   ConversationContextState contextState) {
        return generateWithHistory(question, history, context, plan, contextState);
    }

    public Optional<RagAssistant.Answer> generateStructured(String question, List<ConversationHistoryEntry> history,
                                                             List<VectorStore.Hit> context,
                                                             ConversationRequestRouter.Plan plan,
                                                             ConversationContextState contextState) {
        return generateWithHistory(question, history, context, plan, contextState);
    }

    private Optional<RagAssistant.Answer> generateWithHistory(String question, Object history,
                                                               List<VectorStore.Hit> context,
                                                               ConversationRequestRouter.Plan plan,
                                                               ConversationContextState contextState) {
        var input = new MuseGroundedRequest();
        input.setQuestion(question);
        if (hasHistory(history)) input.setHistory(history);
        input.setSources(context);
        input.setContextState(contextState);
        input.setRequestType(plan == null ? "NEW_REQUEST" : plan.type().name());
        input.setConversationIntent(plan == null ? "GENERAL_CHAT" : plan.intent().name());
        input.setTargetOptions(plan == null ? List.of() : plan.targetOptions());
        input.setContextQuestionNumbers(plan == null ? List.of() : plan.contextQuestionNumbers());
        input.setOptionReference(plan == null
                ? OptionReferenceResolver.Resolution.empty() : plan.optionReference());
        boolean answerOnly = isAnswerOnlyRequest(question);
        ResponseMode responseMode = ResponseMode.forIntent(answerOnly,
                plan == null ? ConversationIntent.GENERAL_CHAT : plan.intent());
        input.setResponseMode(responseMode.name());
        String prompt = PromptManager.generationPrompt(responseMode,
                plan == null ? ConversationRequestRouter.Type.NEW_REQUEST : plan.type(),
                plan == null ? ConversationIntent.GENERAL_CHAT : plan.intent());
        MuseGroundedResponse typedDraft = call("answer_generation", prompt, input,
                payload -> muse.generateGrounded(prompt, payload,
                        StructuredOutputSchema.parametersForTask("answer_generation")));
        JsonNode draft = json.valueToTree(typedDraft);
        if (!draft.path("claims").isArray() || draft.path("explanation").isMissingNode()) {
            throw new InvalidLlmResponseException("Muse generation response did not match the expected contract");
        }
        List<String> missingFields = missingFieldsForIntent(draft, responseMode, plan, context, contextState);
        if (!missingFields.isEmpty()) {
            log.warn("Muse response is incomplete. responseMode={}, intent={}, missingFields={}", responseMode,
                    plan == null ? ConversationIntent.GENERAL_CHAT : plan.intent(), missingFields);
            return Optional.empty();
        }
        List<CitationBuilder.Claim> claims = typedDraft.getClaims() == null
                ? List.of() : typedDraft.getClaims();
        claims = claims.stream().filter(claim -> claim.text() != null && !claim.text().isBlank())
                .map(claim -> new CitationBuilder.Claim(claim.claimId(), claim.text(),
                        claim.claimType() == null ? "SOURCE_FACT" : claim.claimType(),
                        claim.citations() == null ? List.of()
                        : claim.citations().stream().filter(citation -> citation != null
                                && context.stream().anyMatch(hit -> hit.source().chunkId() == citation.chunkId()))
                                .toList()))
                .limit(12).toList();
        if (claims.isEmpty()) return Optional.empty();
        AnswerExplanation explanation = keepRetrievedEvidenceOnly(typedDraft.getExplanation(), context);
        return Optional.of(CitationBuilder.build(claims, context, explanation));
    }

    private static List<String> missingFieldsForIntent(JsonNode response, ResponseMode mode,
                                                       ConversationRequestRouter.Plan plan,
                                                       List<VectorStore.Hit> sources,
                                                       ConversationContextState contextState) {
        List<String> missing = new ArrayList<>();
        JsonNode explanation = response.path("explanation");
        if (mode == ResponseMode.ANSWER_ONLY) {
            if (!explanation.isNull()) missing.add("explanation:null");
            return missing;
        }
        if (response.path("claims").isEmpty()) return missing;
        if (!explanation.isObject()) return List.of("explanation:object");
        ConversationIntent intent = plan == null ? ConversationIntent.GENERAL_CHAT : plan.intent();
        switch (intent) {
            case ANSWER_LOOKUP -> {
                require(missing, explanation, "correctAnswer");
                require(missing, explanation, "answerStatus");
            }
            case ANSWER_EXPLANATION -> {
                if (!hasText(explanation.path("correctExplanation"), "text")) {
                    missing.add("correctExplanation.text");
                }
            }
            case OPTION_EXPLANATION -> missing.addAll(optionAnalysisMissing(
                    explanation, plan, sources, contextState != null && Integer.valueOf(1).equals(contextState.getPartNumber())));
            case OPTION_TRANSLATION -> missing.addAll(optionTranslationMissing(explanation, plan));
            case QUESTION_CLASSIFICATION -> {
                List<Integer> questionNumbers = plan == null ? List.of() : plan.contextQuestionNumbers();
                if (questionNumbers.size() > 1) {
                    JsonNode classifications = explanation.path("questionClassifications");
                    if (!classifications.isArray()) {
                        missing.add("questionClassifications:array");
                    } else for (Integer questionNumber : questionNumbers) {
                        boolean found = false;
                        for (JsonNode item : classifications) {
                            if (item.path("questionNumber").asInt(-1) == questionNumber
                                    && nonBlank(item, "questionType")
                                    && nonBlank(item, "questionTypeLabel")
                                    && item.path("evidence").isArray()
                                    && !item.path("evidence").isEmpty()) {
                                boolean evidenceValid = true;
                                for (JsonNode citation : item.path("evidence")) {
                                    long chunkId = citation.path("chunkId").asLong(-1);
                                    if (!citation.path("chunkId").canConvertToLong()
                                            || !sourceContainsQuote(sources, chunkId,
                                                    citation.path("quote").asText())) {
                                        evidenceValid = false;
                                        break;
                                    }
                                }
                                if (evidenceValid) {
                                    found = true;
                                    break;
                                }
                            }
                        }
                        if (!found) missing.add("questionClassifications[" + questionNumber + "]");
                    }
                } else {
                    require(missing, explanation, "questionType");
                    require(missing, explanation, "questionTypeLabel");
                }
            }
            case QUESTION_COMPARISON -> {
                JsonNode questions = explanation.path("comparison").path("questions");
                if (!questions.isArray() || questions.isEmpty()) missing.add("comparison.questions");
            }
            case QUESTION_TRANSLATION -> {
                if (!hasText(explanation.path("correctExplanation"), "translation")) {
                    missing.add("correctExplanation.translation");
                }
            }
            case QUESTION_SUMMARY -> {
                if (!hasText(explanation.path("correctExplanation"), "text")) missing.add("correctExplanation.text");
            }
            case GRAMMAR_EXPLANATION -> requireNonEmptyArray(missing, explanation.path("teachingContent"), "grammar");
            case VOCABULARY_EXPLANATION -> requireNonEmptyArray(missing, explanation.path("teachingContent"), "vocabulary");
            default -> { }
        }
        missing.addAll(invalidClaimCitations(response.path("claims"), sources));
        return missing;
    }

    private static List<String> optionAnalysisMissing(JsonNode explanation, ConversationRequestRouter.Plan plan,
                                                      List<VectorStore.Hit> sources, boolean partOne) {
        List<String> missing = new ArrayList<>();
        JsonNode analysis = explanation.path("optionAnalysis");
        if (!analysis.isArray()) return List.of("optionAnalysis:array");
        List<String> required = plan == null ? List.of() : plan.targetOptions();
        if (required.isEmpty()) missing.add("targetOptions");
        Map<String, JsonNode> byOption = new LinkedHashMap<>();
        for (JsonNode item : analysis) {
            String letter = item.path("option").asText("").toUpperCase(Locale.ROOT);
            if (!letter.isBlank()) byOption.putIfAbsent(letter, item);
        }
        if (byOption.size() != required.size()) missing.add("optionAnalysis:exactly one entry per targetOption");
        String correctAnswer = explanation.path("correctAnswer").asText("").toUpperCase(Locale.ROOT);
        if (correctAnswer.isBlank()) missing.add("correctAnswer");
        require(missing, explanation, "answerStatus");
        boolean keyedAnswerSupported = sourceSupportsAnswerKey(sources, correctAnswer);
        if (!keyedAnswerSupported) missing.add("correctAnswer.notSupportedByAnswerKey");
        else if (!"VERIFIED_BY_SOURCE".equalsIgnoreCase(explanation.path("answerStatus").asText())) {
            missing.add("answerStatus=VERIFIED_BY_SOURCE");
        }
        if (!explanation.path("sourceLimitations").isArray()) missing.add("sourceLimitations:array");
        for (String option : required) {
            String prefix = "optionAnalysis[" + option + "]";
            JsonNode found = byOption.get(option.toUpperCase(Locale.ROOT));
            if (found == null) {
                missing.add(prefix);
                continue;
            }
            if (!nonBlank(found, "optionText") && !nonBlank(found, "text")) {
                missing.add(prefix + ".optionText");
            } else {
                String optionText = nonBlank(found, "optionText")
                        ? found.path("optionText").asText() : found.path("text").asText();
                if (!sourceHasOptionText(sources, option, optionText)) {
                    missing.add(prefix + ".optionText.notAttachedToOptionInSources");
                }
            }
            require(missing, found, "translation", prefix);
            require(missing, found, "explanation", prefix);
            String expectedKeyStatus = option.equalsIgnoreCase(correctAnswer) ? "KEYED" : "NOT_KEYED";
            if (!expectedKeyStatus.equalsIgnoreCase(found.path("keyStatus").asText())) {
                missing.add(prefix + ".keyStatus=" + expectedKeyStatus);
            }
            if (partOne && !"UNVERIFIABLE".equalsIgnoreCase(found.path("verificationStatus").asText())) {
                missing.add(prefix + ".verificationStatus=UNVERIFIABLE");
            } else if (!nonBlank(found, "verificationStatus")) {
                missing.add(prefix + ".verificationStatus");
            }
            JsonNode language = found.path("languageAnalysis");
            require(missing, language, "actionMeaning", prefix + ".languageAnalysis");
            requireArray(missing, language, "vocabulary", prefix + ".languageAnalysis");
            requireArray(missing, language, "grammar", prefix + ".languageAnalysis");
            validateLanguageItems(missing, language.path("vocabulary"), prefix + ".languageAnalysis.vocabulary");
            validateLanguageItems(missing, language.path("grammar"), prefix + ".languageAnalysis.grammar");
            requireNonEmptyArray(missing, language, "vocabulary", prefix + ".languageAnalysis");
            requireNonEmptyArray(missing, language, "grammar", prefix + ".languageAnalysis");
            JsonNode evidence = found.path("evidence");
            if (!evidence.isArray() || evidence.isEmpty()) missing.add(prefix + ".evidence");
            else for (JsonNode citation : evidence) {
                if (!citation.path("chunkId").canConvertToLong()
                        || sources.stream().noneMatch(hit -> hit.source().chunkId() == citation.path("chunkId").asLong())
                        || !sourceContainsQuote(sources, citation.path("chunkId").asLong(),
                                citation.path("quote").asText())) {
                    missing.add(prefix + ".evidence.invalidCitation");
                }
            }
            if (!option.equalsIgnoreCase(correctAnswer)) {
                JsonNode comparison = found.path("comparisonWithCorrectAnswer");
                require(missing, comparison, "correctOption", prefix + ".comparisonWithCorrectAnswer");
                require(missing, comparison, "correctOptionText", prefix + ".comparisonWithCorrectAnswer");
                require(missing, comparison, "difference", prefix + ".comparisonWithCorrectAnswer");
                require(missing, comparison, "reasonNotCorrect", prefix + ".comparisonWithCorrectAnswer");
                if (!correctAnswer.equalsIgnoreCase(comparison.path("correctOption").asText())) {
                    missing.add(prefix + ".comparisonWithCorrectAnswer.correctOption=" + correctAnswer);
                }
                if (nonBlank(comparison, "correctOptionText")
                        && !sourceHasOptionText(sources, correctAnswer,
                                comparison.path("correctOptionText").asText())) {
                    missing.add(prefix + ".comparisonWithCorrectAnswer.correctOptionText.notInSources");
                }
            } else if (!found.path("comparisonWithCorrectAnswer").isNull()
                    && !found.path("comparisonWithCorrectAnswer").isMissingNode()) {
                missing.add(prefix + ".comparisonWithCorrectAnswer:null for keyed option");
            }
        }
        if (partOne && !hasLimitation(explanation.path("sourceLimitations"), "MISSING_IMAGE")) {
            missing.add("sourceLimitations[MISSING_IMAGE]");
        }
        return missing;
    }

    private static List<String> optionTranslationMissing(JsonNode explanation,
                                                         ConversationRequestRouter.Plan plan) {
        List<String> missing = new ArrayList<>();
        JsonNode analysis = explanation.path("optionAnalysis");
        if (!analysis.isArray()) return List.of("optionAnalysis:array");
        for (String option : plan == null ? List.<String>of() : plan.targetOptions()) {
            boolean found = false;
            for (JsonNode item : analysis) {
                if (option.equalsIgnoreCase(item.path("option").asText()) && nonBlank(item, "translation")) {
                    found = true;
                    break;
                }
            }
            if (!found) missing.add("optionAnalysis[" + option + "].translation");
        }
        return missing;
    }

    private static List<String> invalidClaimCitations(JsonNode claims, List<VectorStore.Hit> sources) {
        List<String> invalid = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (int index = 0; index < claims.size(); index++) {
            JsonNode claim = claims.get(index);
            String claimId = claim.path("claimId").asText("");
            if (claimId.isBlank() || !ids.add(claimId)) invalid.add("claims[" + index + "].claimId");
            if (!nonBlank(claim, "text")) invalid.add("claims[" + index + "].text");
            String claimType = claim.path("claimType").asText("");
            if (!"SOURCE_FACT".equals(claimType) && !"TEACHING_INFERENCE".equals(claimType)) {
                invalid.add("claims[" + index + "].claimType");
            }
            JsonNode citations = claim.path("citations");
            if ("SOURCE_FACT".equals(claimType)
                    && (!citations.isArray() || citations.isEmpty())) {
                invalid.add("claims[" + index + "].citations");
                continue;
            }
            if (citations.isArray()) for (JsonNode citation : citations) {
                long chunkId = citation.path("chunkId").asLong(-1);
                String quote = citation.path("quote").asText("");
                boolean verified = sourceContainsQuote(sources, chunkId, quote);
                if (!verified) invalid.add("claims[" + index + "].citations.invalid");
            }
        }
        return invalid;
    }

    private static void validateLanguageItems(List<String> missing, JsonNode items, String prefix) {
        if (!items.isArray()) return;
        for (int index = 0; index < items.size(); index++) {
            JsonNode item = items.get(index);
            require(missing, item, "term", prefix + "[" + index + "]");
            require(missing, item, "meaning", prefix + "[" + index + "]");
            require(missing, item, "explanation", prefix + "[" + index + "]");
        }
    }

    private static boolean sourceContainsQuote(List<VectorStore.Hit> sources, long chunkId, String quote) {
        if (quote == null || quote.isBlank()) return false;
        String normalizedQuote = quote.replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
        return sources.stream().anyMatch(hit -> hit.source().chunkId() == chunkId
                && hit.text().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT).contains(normalizedQuote));
    }

    private static boolean anySourceContainsQuote(List<VectorStore.Hit> sources, String quote) {
        if (quote == null || quote.isBlank()) return false;
        String normalizedQuote = quote.replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
        return sources.stream().anyMatch(hit -> hit.text().replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT).contains(normalizedQuote));
    }

    private static boolean sourceHasOptionText(List<VectorStore.Hit> sources, String option, String text) {
        if (option == null || !option.matches("(?i)[A-D]") || text == null || text.isBlank()) return false;
        String expected = normalizeForMatching("(" + option.toUpperCase(Locale.ROOT) + ")" + text);
        return sources.stream().anyMatch(hit -> normalizeForMatching(hit.text()).contains(expected));
    }

    private static boolean sourceSupportsAnswerKey(List<VectorStore.Hit> sources, String answer) {
        if (answer == null || !answer.matches("(?i)[A-D]")) return false;
        String letter = Pattern.quote(answer.toUpperCase(Locale.ROOT));
        Pattern keyedAnswer = Pattern.compile(
                "(?i)(?:answer\\s*key|correct\\s*answer|answer|dap\\s*an(?:\\s*dung)?)"
                        + "\\s*[:#-]?\\s*\\(?" + letter + "\\)?(?:\\b|$)");
        return sources.stream().anyMatch(hit -> keyedAnswer.matcher(normalizeAccents(hit.text())).find());
    }

    private static String normalizeForMatching(String value) {
        return normalizeAccents(value).replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    private static String normalizeAccents(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D');
    }

    private static boolean hasLimitation(JsonNode limitations, String type) {
        if (!limitations.isArray()) return false;
        for (JsonNode limitation : limitations) {
            if (type.equalsIgnoreCase(limitation.path("type").asText())) return true;
        }
        return false;
    }

    private static void requireNonEmptyArray(List<String> missing, JsonNode object, String field) {
        requireNonEmptyArray(missing, object, field, "teachingContent");
    }

    private static void requireNonEmptyArray(List<String> missing, JsonNode object, String field, String prefix) {
        JsonNode value = object.path(field);
        if (!value.isArray() || value.isEmpty()) missing.add(prefix + "." + field);
    }

    private static void requireArray(List<String> missing, JsonNode object, String field, String prefix) {
        if (!object.path(field).isArray()) missing.add(prefix + "." + field + ":array");
    }

    private static void require(List<String> missing, JsonNode object, String field) {
        require(missing, object, field, "explanation");
    }

    private static void require(List<String> missing, JsonNode object, String field, String prefix) {
        if (!nonBlank(object, field)) missing.add(prefix + "." + field);
    }

    private static boolean hasText(JsonNode object, String field) {
        return nonBlank(object, field);
    }

    private static boolean nonBlank(JsonNode object, String field) {
        return object != null && object.path(field).isTextual() && !object.path(field).asText().isBlank();
    }

    private static AnswerExplanation keepRetrievedEvidenceOnly(AnswerExplanation explanation,
                                                                List<VectorStore.Hit> context) {
        if (explanation == null) return null;
        var chunkIds = context.stream().map(hit -> hit.source().chunkId()).collect(Collectors.toSet());
        var correct = explanation.correctExplanation();
        if (correct != null) {
            correct = new AnswerExplanation.ExplanationDetail(correct.text(), correct.translation(),
                    safeEvidence(correct.evidence(), chunkIds));
        }
        var options = explanation.optionAnalysis() == null ? List.<AnswerExplanation.OptionAnalysis>of()
                : explanation.optionAnalysis().stream().filter(Objects::nonNull).map(option ->
                    new AnswerExplanation.OptionAnalysis(option.option(), option.optionText(), option.translation(),
                            option.keyStatus(), option.verificationStatus(),
                            "KEYED".equalsIgnoreCase(option.keyStatus()), option.errorType(),
                            option.explanation(), option.languageAnalysis(), option.comparisonWithCorrectAnswer(),
                            safeEvidence(option.evidence(), chunkIds))).toList();
        return new AnswerExplanation(explanation.questionNumber(), explanation.correctAnswer(),
                explanation.answerStatus(), correct, options, explanation.teachingContent(),
                explanation.questionType(), explanation.questionTypeLabel(), explanation.comparison(),
                explanation.sourceLimitations(), explanation.questionClassifications() == null ? List.of()
                        : explanation.questionClassifications().stream().filter(Objects::nonNull)
                                .map(item -> new AnswerExplanation.QuestionTypeResult(item.questionNumber(),
                                        item.questionType(), item.questionTypeLabel(),
                                        safeEvidence(item.evidence(), chunkIds))).toList());
    }

    private static List<AnswerExplanation.Evidence> safeEvidence(List<AnswerExplanation.Evidence> evidence,
                                                                   Set<Long> chunkIds) {
        if (evidence == null) return List.of();
        return evidence.stream().filter(item -> item != null && chunkIds.contains(item.chunkId())).toList();
    }

    public RagAssistant.Answer generateGeneral(String question, String history) {
        return generateGeneral(question, history, null, ConversationIntent.GENERAL_CHAT);
    }

    public RagAssistant.Answer generateGeneral(String question, String history,
                                                ConversationContextState contextState) {
        return generateGeneral(question, history, contextState, ConversationIntent.GENERAL_CHAT);
    }

    public RagAssistant.Answer generateGeneral(String question, String history,
                                                ConversationContextState contextState,
                                                ConversationIntent intent) {
        return generateGeneralWithHistory(question, history, contextState, intent);
    }

    public RagAssistant.Answer generateGeneralStructured(String question,
                                                          List<ConversationHistoryEntry> history,
                                                          ConversationContextState contextState,
                                                          ConversationIntent intent) {
        return generateGeneralWithHistory(question, history, contextState, intent);
    }

    private RagAssistant.Answer generateGeneralWithHistory(String question, Object history,
                                                             ConversationContextState contextState,
                                                             ConversationIntent intent) {
        var input = new MuseGeneralChatRequest();
        input.setQuestion(question);
        if (hasHistory(history)) input.setHistory(history);
        input.setContextState(contextState);
        input.setConversationIntent(intent == null ? ConversationIntent.GENERAL_CHAT.name() : intent.name());
        input.setResponseMode("GENERAL_CHAT");
        MuseGeneralChatResponse response = call("general_chat", PromptManager.GENERAL_CHAT, input,
                payload -> muse.generateGeneral(PromptManager.GENERAL_CHAT, payload,
                        StructuredOutputSchema.parametersForTask("general_chat")));
        String answer = response == null ? null : response.getAnswer();
        if (answer == null || answer.isBlank() || answer.length() > 4000) {
            throw new InvalidLlmResponseException("Muse general-chat response did not match the expected contract");
        }
        return new RagAssistant.Answer(answer.strip(), List.of());
    }

    private static boolean hasHistory(Object history) {
        if (history == null) return false;
        if (history instanceof List<?> entries) return !entries.isEmpty();
        if (history instanceof CharSequence text) {
            String value = text.toString().strip();
            return !value.isEmpty() && !"[]".equals(value);
        }
        return true;
    }

    private static boolean isAnswerOnlyRequest(String question) {
        String normalized = Normalizer.normalize(question, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('\u0111', 'd').replace('\u0110', 'D');
        return ANSWER_ONLY_REQUEST.matcher(normalized).matches()
                && !EXPLANATION_REQUEST.matcher(normalized).matches();
    }

    private <T> T call(String task, String prompt, Object data, Function<String, T> invocation) {
        String payload;
        try {
            payload = json.writeValueAsString(data);
        } catch (JsonProcessingException ex) {
            throw new InvalidLlmResponseException("Could not encode LLM request", ex);
        }
        String requestFields = data instanceof Map<?, ?> values
                ? values.keySet().toString() : data.getClass().getSimpleName();
        log.debug("Muse request prepared. task={}, model={}, promptChars={}, payloadChars={}, fields={}",
                task, modelName, prompt.length(), payload.length(), requestFields);
        if (log.isDebugEnabled()) {
            log.debug("Muse request content. task={}, model={}, prompt={}, payload={}", task, modelName,
                    logExcerpt(prompt), logExcerpt(payload));
        }
        long startedAt = System.nanoTime();
        String correlationId = UUID.randomUUID().toString();
        try {
            T response = invocation.apply(payload);
            String serialized = json.writeValueAsString(response);
            String loggedResponse = serialized == null ? "<null>" : serialized.substring(0,
                    Math.min(serialized.length(), MAX_LOGGED_RESPONSE_CHARS));
            long elapsedMs = (System.nanoTime() - startedAt) / 1_000_000;
            log.debug("Muse AI Service response received. task={}, model={}, elapsedMs={}, correlationId={}, "
                            + "responseLength={}, truncated={}, response={}", task, modelName, elapsedMs,
                    correlationId, serialized == null ? -1 : serialized.length(),
                    serialized != null && serialized.length() > MAX_LOGGED_RESPONSE_CHARS, loggedResponse);
            return response;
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
    }

    private static String logExcerpt(String value) {
        if (value == null || value.length() <= MAX_LOGGED_REQUEST_CHARS) return value;
        return value.substring(0, MAX_LOGGED_REQUEST_CHARS) + "...[truncated; chars=" + value.length() + "]";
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
