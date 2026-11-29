package com.phungvanlong.trektoeic.ai.orchestration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.ai.context.ContextBuilder;
import com.phungvanlong.trektoeic.ai.exception.RagUnavailableException;
import com.phungvanlong.trektoeic.ai.generation.AnswerGenerator;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;
import com.phungvanlong.trektoeic.ai.memory.ConversationMemoryService;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;
import com.phungvanlong.trektoeic.ai.retrieval.RetrievalService;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class ConversationAssistant {
    private static final Logger log = LoggerFactory.getLogger(ConversationAssistant.class);
    private static final Pattern DOCUMENT_QUESTION = Pattern.compile(
            "(?iu)(?:(?=.*\\bets\\b)(?=.*\\btest\\s*\\d+\\b)"
                    + "|(?=.*\\b(?:test\\s*\\d+|part\\s*\\d+)\\b)"
                    + "(?=.*\\b(?:cau|question)\\s*#?\\s*\\d+\\b))");
    private static final Pattern OPTION_ANALYSIS = Pattern.compile(
            "(?iu)\\b(?:[a-d]\\b.{0,20}\\b(?:sai|dung|wrong|right|incorrect|correct)\\b|"
                    + "(?:why|tai sao|vi sao|giai thich|explain)\\b.{0,80}\\b(?:option\\s*)?[a-d]\\b)");
    private record HistoryTurn(String question, String answer) {}
    public record Reply(String answer, List<VectorStore.Source> sources, UUID conversationId,
                        AnswerExplanation explanation, List<VectorStore.Hit> retrievedChunks) {}

    private final ConversationMemoryService memory;
    private final RetrievalService retrieval;
    private final AnswerGenerator generator;
    private final ClarificationGenerator clarification;
    private final ObjectMapper json;
    private final MeterRegistry metrics;

    public ConversationAssistant(ConversationMemoryService memory, RetrievalService retrieval,
                                 AnswerGenerator generator, ClarificationGenerator clarification,
                                 ObjectMapper json, MeterRegistry metrics) {
        this.memory = memory;
        this.retrieval = retrieval;
        this.generator = generator;
        this.clarification = clarification;
        this.json = json;
        this.metrics = metrics;
    }

    public Reply answer(long account, UUID id, String question, MetadataFilter filters) throws JsonProcessingException {
        var snapshot = memory.load(account, id);
        var recent = new ArrayList<HistoryTurn>();
        String history = "[]";
        for (int i = snapshot.turns().size() - 1; i >= 0; i--) {
            var turn = snapshot.turns().get(i);
            recent.add(0, new HistoryTurn(ContextBuilder.prefix(turn.question(), 650),
                    ContextBuilder.prefix(turn.answer(), 650)));
            String encoded = json.writeValueAsString(recent);
            if (encoded.length() > 4000) break;
            history = encoded;
        }
        var plan = ConversationRequestRouter.route(question, snapshot.turns());
        boolean requiresToeicEvidence = requiresToeicEvidence(question, plan);
        metrics.counter("rag.conversation.route", "type", plan.type().name()).increment();
        boolean generalIntent = false;
        List<VectorStore.Hit> retrieved;
        try {
            if (plan.type() == ConversationRequestRouter.Type.NEW_REQUEST) {
                var retrievalResult = retrieval.retrieveWithIntent(question, filters, history);
                retrieved = retrievalResult.chunks();
                generalIntent = retrievalResult.generalIntent();
            } else {
                retrieved = switch (plan.type()) {
                    case CONTEXT_FOLLOW_UP -> matchingContext(plan, snapshot.turns());
                    case CLARIFY_TEST -> List.of();
                    case RESOLVED_CLARIFICATION -> retrieval.retrieve(plan.resolvedQuestion(), filters, history);
                    case NEW_REQUEST -> throw new IllegalStateException("New requests use intent-aware retrieval");
                };
            }
        } catch (RagUnavailableException ex) {
            if (requiresToeicEvidence) throw ex;
            log.warn("RAG retrieval unavailable; continuing with general chat");
            retrieved = List.of();
            generalIntent = true;
        }
        if (plan.type() == ConversationRequestRouter.Type.CONTEXT_FOLLOW_UP) {
            log.debug("RAG request routed to previous-turn context; retrieval skipped targetOptions={}",
                    plan.targetOptions());
        } else if (plan.type() == ConversationRequestRouter.Type.CLARIFY_TEST) {
            log.debug("RAG request needs a test number; document retrieval skipped");
        } else {
            log.debug("RAG request routed to document retrieval");
        }
        var sources = generalIntent ? List.<VectorStore.Hit>of() : ContextBuilder.best(retrieved);
        var displayedChunks = generalIntent ? List.<VectorStore.Hit>of() : ContextBuilder.bounded(retrieved);
        String generationQuestion = plan.type() == ConversationRequestRouter.Type.RESOLVED_CLARIFICATION
                ? plan.resolvedQuestion() : question;
        var result = sources.isEmpty() ? Optional.<RagAssistant.Answer>empty()
                : generate(generationQuestion, history, sources, plan);
        boolean useGeneralChat = !requiresToeicEvidence && (generalIntent || result.isEmpty())
                && plan.type() != ConversationRequestRouter.Type.CLARIFY_TEST;
        if (useGeneralChat) result = Optional.of(generator.generateGeneral(question, history));
        var answer = result.orElseGet(() -> new RagAssistant.Answer(
                plan.type() == ConversationRequestRouter.Type.CLARIFY_TEST
                        ? clarification.askForTestNumber(plan.resolvedQuestion() == null
                                ? question : plan.resolvedQuestion())
                        : "Chưa đủ bằng chứng từ tài liệu TOEIC để trả lời.", List.of()));
        metrics.counter("rag.generation.outcome", "status",
                useGeneralChat ? "general_chat" : result.isPresent() ? "accepted"
                        : sources.isEmpty() ? "no_sources" : "rejected").increment();
        var reusableContext = result.isPresent() && !useGeneralChat ? sources : List.<VectorStore.Hit>of();
        var pendingRequest = plan.type() == ConversationRequestRouter.Type.CLARIFY_TEST
                ? new ConversationMemoryService.PendingRequest(
                        plan.resolvedQuestion() == null ? question : plan.resolvedQuestion(), plan.missingField())
                : null;
        return new Reply(answer.answer(), answer.sources(),
                memory.save(account, snapshot, question, answer, reusableContext, pendingRequest), answer.explanation(),
                displayedChunks);
    }

    private Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> sources,
                                                   ConversationRequestRouter.Plan plan) {
        return metrics.timer("rag.generation.duration", "stage", "grounded")
                .record(() -> generator.generate(question, history, sources, plan));
    }

    private static List<VectorStore.Hit> matchingContext(ConversationRequestRouter.Plan plan,
                                                          List<ConversationMemoryService.Turn> turns) {
        int index = plan.contextTurnIndex() >= 0 ? plan.contextTurnIndex() : turns.size() - 1;
        return turns.get(index).sources();
    }

    private static boolean requiresToeicEvidence(String question, ConversationRequestRouter.Plan plan) {
        String normalized = Normalizer.normalize(question, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
        return plan.type() != ConversationRequestRouter.Type.NEW_REQUEST
                || !plan.targetOptions().isEmpty()
                || DOCUMENT_QUESTION.matcher(normalized).find()
                || OPTION_ANALYSIS.matcher(normalized).find();
    }
}
