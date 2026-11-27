package com.phungvanlong.trektoeic.ai.orchestration;

import com.phungvanlong.trektoeic.ai.context.ContextBuilder;
import com.phungvanlong.trektoeic.ai.generation.AnswerGenerator;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;
import com.phungvanlong.trektoeic.ai.retrieval.RetrievalService;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import java.util.List;
import java.util.Optional;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RagAssistant {
    public record Answer(String answer, List<VectorStore.Source> sources, AnswerExplanation explanation) {
        public Answer(String answer, List<VectorStore.Source> sources) {
            this(answer, sources, null);
        }
    }

    private final RetrievalService retrieval;
    private final AnswerGenerator generator;
    private final MeterRegistry metrics;

    public RagAssistant(RetrievalService retrieval, AnswerGenerator generator, MeterRegistry metrics) {
        this.retrieval = retrieval;
        this.generator = generator;
        this.metrics = metrics;
    }

    public Answer answer(String original) {
        return answer(original, null);
    }

    public Answer answer(String original, MetadataFilter filters) {
        var hits = ContextBuilder.bounded(retrieval.retrieve(original, filters));
        if (hits.isEmpty()) {
            metrics.counter("rag.generation.outcome", "status", "no_sources").increment();
            return insufficientEvidence();
        }
        Optional<Answer> answer = metrics.timer("rag.generation.duration", "stage", "grounded")
                .record(() -> generator.generate(original, "[]", hits));
        metrics.counter("rag.generation.outcome", "status", answer.isPresent() ? "accepted" : "rejected")
                .increment();
        return answer.orElseGet(RagAssistant::insufficientEvidence);
    }

    private static Answer insufficientEvidence() {
        return new Answer("Chưa đủ bằng chứng từ tài liệu TOEIC để trả lời.", List.of());
    }

}
