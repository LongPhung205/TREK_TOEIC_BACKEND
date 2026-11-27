package com.phungvanlong.trektoeic.ai.generation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.ai.exception.RagUnavailableException;
import com.phungvanlong.trektoeic.ai.context.CitationBuilder;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.validation.GroundingValidator;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.openai.OpenAiChatModel;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class AnswerGenerator {
    private static final Logger log = LoggerFactory.getLogger(AnswerGenerator.class);
    private final OpenAiChatModel muse;
    private final ObjectMapper json;

    public AnswerGenerator(@Qualifier("museStandard") OpenAiChatModel muse, ObjectMapper json) {
        this.muse = muse;
        this.json = json;
    }

    public Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> context) {
        JsonNode draft = call(PromptManager.GENERATE, Map.of("question", question, "history", history, "sources", context));
        var claims = GroundingValidator.validate(draft, context);
        if (claims.isEmpty()) return Optional.empty();
        JsonNode explanationNode = draft.path("explanation");
        AnswerExplanation explanation = null;
        if (!explanationNode.isMissingNode() && !explanationNode.isNull()) {
            var validatedExplanation = GroundingValidator.validateExplanation(explanationNode, context);
            if (validatedExplanation.isEmpty()) return Optional.empty();
            explanation = validatedExplanation.get();
        } else if (GroundingValidator.hasAnswerableMultipleChoice(context)) {
            return Optional.empty();
        }
        JsonNode verdict = call(PromptManager.VERIFY, Map.of(
                "question", question,
                "history", history,
                "sources", context,
                "claims", claims.get(),
                "explanation", explanation == null ? "" : explanation));
        return GroundingValidator.supported(verdict, claims.get().size(), explanation != null)
                ? Optional.of(CitationBuilder.build(claims.get(), context, explanation)) : Optional.empty();
    }

    private JsonNode call(String prompt, Object data) {
        String raw;
        try {
            raw = muse.chat(List.of(SystemMessage.from(prompt), UserMessage.from(json.writeValueAsString(data))))
                    .aiMessage().text();
        } catch (Exception ex) {
            log.warn("Muse answer-generation request failed ({})", ex.getClass().getSimpleName());
            throw new RagUnavailableException();
        }
        if (raw == null || raw.length() > 50_000) return null;
        try {
            return json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(raw);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
