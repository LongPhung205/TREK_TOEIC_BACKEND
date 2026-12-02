package com.phungvanlong.trektoeic.ai.reranking;

import com.phungvanlong.trektoeic.ai.config.RagConfig;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.cohere.CohereScoringModel;
import dev.langchain4j.model.scoring.ScoringModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RerankingService {
    private static final int MAX_RESULTS = 5;
    private final ScoringModel scoringModel;

    @Autowired
    public RerankingService(Environment env) {
        this(CohereScoringModel.builder()
                .baseUrl("https://api.cohere.com/v2/")
                .apiKey(RagConfig.required(env, "cohere.api.key"))
                .modelName(RagConfig.required(env, "cohere.rerank.model"))
                .timeout(Duration.ofSeconds(6))
                .maxRetries(0)
                .build());
    }

    RerankingService(ScoringModel scoringModel) {
        this.scoringModel = scoringModel;
    }

    public List<VectorStore.Hit> rank(String question, List<VectorStore.Hit> candidates, Double threshold) {
        if (candidates.isEmpty()) return List.of();
        try {
            int top = Math.min(MAX_RESULTS, candidates.size());
            List<Double> scores = scoringModel.scoreAll(
                    candidates.stream().map(hit -> TextSegment.from(hit.text())).toList(), question).content();
            if (scores.size() != candidates.size() || scores.stream().anyMatch(score -> score == null
                    || !Double.isFinite(score) || score < 0 || score > 1)) {
                throw new IllegalStateException("Invalid reranking result");
            }
            return IntStream.range(0, scores.size())
                    .boxed()
                    .sorted((left, right) -> Double.compare(scores.get(right), scores.get(left)))
                    .limit(top)
                    .filter(index -> threshold == null || scores.get(index) >= threshold)
                    .map(candidates::get)
                    .toList();
        } catch (RuntimeException ex) {
            throw new IllegalStateException("Reranking request failed", ex);
        }
    }

}
