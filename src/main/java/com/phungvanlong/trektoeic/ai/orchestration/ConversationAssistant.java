package com.phungvanlong.trektoeic.ai.orchestration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.ai.context.ContextBuilder;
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
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class ConversationAssistant {
    public record Reply(String answer, List<VectorStore.Source> sources, UUID conversationId,
                        AnswerExplanation explanation) {}

    private final ConversationMemoryService memory;
    private final RetrievalService retrieval;
    private final AnswerGenerator generator;
    private final ObjectMapper json;
    private final MeterRegistry metrics;

    public ConversationAssistant(ConversationMemoryService memory, RetrievalService retrieval,
                                 AnswerGenerator generator, ObjectMapper json, MeterRegistry metrics) {
        this.memory = memory;
        this.retrieval = retrieval;
        this.generator = generator;
        this.json = json;
        this.metrics = metrics;
    }

    public Reply answer(long account, UUID id, String question, MetadataFilter filters) throws JsonProcessingException {
        var snapshot = memory.load(account, id);
        var recent = new ArrayList<ConversationMemoryService.Turn>();
        String history = "[]";
        for (int i = snapshot.turns().size() - 1; i >= 0; i--) {
            var turn = snapshot.turns().get(i);
            recent.add(0, new ConversationMemoryService.Turn(ContextBuilder.prefix(turn.question(), 650),
                    ContextBuilder.prefix(turn.answer(), 650)));
            String encoded = json.writeValueAsString(recent);
            if (encoded.length() > 4000) break;
            history = encoded;
        }
        var sources = ContextBuilder.bounded(retrieval.retrieve(question, filters, history));
        var result = sources.isEmpty() ? Optional.<RagAssistant.Answer>empty()
                : generate(question, history, sources);
        var answer = result.orElseGet(() -> new RagAssistant.Answer(
                "Chưa đủ bằng chứng từ tài liệu TOEIC để trả lời.", List.of()));
        metrics.counter("rag.generation.outcome", "status",
                result.isPresent() ? "accepted" : sources.isEmpty() ? "no_sources" : "rejected").increment();
        return new Reply(answer.answer(), answer.sources(), memory.save(account, snapshot, question, answer),
                answer.explanation());
    }

    private Optional<RagAssistant.Answer> generate(String question, String history, List<VectorStore.Hit> sources) {
        return metrics.timer("rag.generation.duration", "stage", "grounded")
                .record(() -> generator.generate(question, history, sources));
    }
}
