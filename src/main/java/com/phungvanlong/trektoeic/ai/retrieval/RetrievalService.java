package com.phungvanlong.trektoeic.ai.retrieval;

import com.phungvanlong.trektoeic.ai.exception.RagUnavailableException;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.config.RagConfig;
import com.phungvanlong.trektoeic.ai.embedding.CohereEmbeddings;
import com.phungvanlong.trektoeic.ai.reranking.RerankingService;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RetrievalService {
    private static final Logger log = LoggerFactory.getLogger(RetrievalService.class);
    public record RetrievalResult(List<VectorStore.Hit> chunks, boolean generalIntent) {
        public RetrievalResult {
            chunks = List.copyOf(chunks);
        }
    }
    private final QueryRewriter rewriter;
    private final CohereEmbeddings cohere;
    private final VectorStore store;
    private final RagConfig.Retrieval config;
    private final RerankingService reranker;
    private final MeterRegistry metrics;

    public RetrievalService(QueryRewriter rewriter, CohereEmbeddings cohere, VectorStore store,
                            RagConfig.Retrieval config, RerankingService reranker, MeterRegistry metrics) {
        this.rewriter = rewriter;
        this.cohere = cohere;
        this.store = store;
        this.config = config;
        this.reranker = reranker;
        this.metrics = metrics;
    }

    public List<VectorStore.Hit> retrieve(String original, MetadataFilter filters) {
        return retrieve(original, filters, "[]");
    }

    public List<VectorStore.Hit> retrieve(String original, MetadataFilter filters, String history) {
        return retrieveWithIntent(original, filters, history).chunks();
    }

    public List<VectorStore.Hit> retrieveByChunkIds(List<Long> chunkIds) {
        return store.findByIds(chunkIds);
    }

    public RetrievalResult retrieveWithIntent(String original, MetadataFilter filters, String history) {
       
        var analysis = timed("contributor", () -> rewriter.analyze(original, history));
        metrics.counter("rag.retrieval.intent", "intent", analysis.classification().intent().name(),
                "category", analysis.classification().categoryHint() == null
                        ? "NONE" : analysis.classification().categoryHint().name()).increment();
        if (analysis.fallback()) fallback("contributor");

        boolean generalIntent = !analysis.fallback()
                && analysis.classification().intent() == QueryClassifier.Intent.OTHER
                && QueryRewriter.identifierQuery(original).isBlank();
        if (generalIntent) {
            log.debug("RAG retrieval skipped for general chat intent");
            metrics.counter("rag.retrieval.outcome", "sources", "skipped_general").increment();
            return new RetrievalResult(List.of(), true);
        }
         log.debug("RAG chunk search started strategy={}", config.advancedEnabled() ? "hybrid" : "vector");

        int limit = config.advancedEnabled() ? HybridRetriever.MAX_RERANK_CANDIDATES : 5;
        List<VectorStore.Hit> lexical = config.advancedEnabled()
                ? timed("keyword", () -> store.keywordSearch(original, filters, limit,
                        cohere.modelName(), CohereEmbeddings.DIMENSION)) : List.of();
        String identifiers = QueryRewriter.identifierQuery(original);
        List<VectorStore.Hit> identifierMatches = config.advancedEnabled() && !sameQuery(identifiers, original)
                ? timed("keyword_identifiers", () -> store.keywordSearch(identifiers, filters, limit,
                        cohere.modelName(), CohereEmbeddings.DIMENSION)) : List.of();
        List<VectorStore.Hit> vector;
        try {
            vector = timed("vector", () -> vectorSearch(original, analysis.query(), filters, limit));
        } catch (RagUnavailableException ex) {
            if (lexical.isEmpty() && identifierMatches.isEmpty()) throw ex;
            fallback("vector");
            vector = List.of();
        }
        metrics.summary("rag.retrieval.candidates", "branch", "vector").record(vector.size());
        metrics.summary("rag.retrieval.candidates", "branch", "keyword").record(lexical.size());
        metrics.summary("rag.retrieval.candidates", "branch", "keyword_identifiers")
                .record(identifierMatches.size());
        var results = config.advancedEnabled()
                ? rerank(original, HybridRetriever.fuseBranches(List.of(vector, lexical, identifierMatches)))
                : vector;
        logResults(results);
        metrics.counter("rag.retrieval.outcome", "sources", results.isEmpty() ? "empty" : "found").increment();
        return new RetrievalResult(results, false);
    }

    private List<VectorStore.Hit> vectorSearch(String original, String revised, MetadataFilter filters, int limit) {
        var hits = store.search(cohere.query(revised), config.minSimilarity(), filters, limit,
                cohere.modelName(), CohereEmbeddings.DIMENSION);
        return hits.isEmpty() && !original.equals(revised)
                ? store.search(cohere.query(original), config.minSimilarity(), filters, limit,
                        cohere.modelName(), CohereEmbeddings.DIMENSION) : hits;
    }

    private List<VectorStore.Hit> rerank(String question, List<VectorStore.Hit> candidates) {
        if (candidates.isEmpty()) return List.of();
        try {
            return timed("rerank", () -> reranker.rank(question, candidates, config.minRerankScore()));
        } catch (IllegalStateException ex) {
            log.warn("Reranking failed; using fused candidate order. type={}, message={}",
                    ex.getClass().getSimpleName(), ex.getMessage(), ex);
            fallback("rerank");
            return candidates.stream().limit(8).toList();
        }
    }

    private static boolean sameQuery(String left, String right) {
        return left == null || left.isBlank()
                || left.replaceAll("[\\p{Punct}\\p{P}\\s]+", " ").strip()
                        .equalsIgnoreCase(right.replaceAll("[\\p{Punct}\\p{P}\\s]+", " ").strip());
    }

    private void logResults(List<VectorStore.Hit> results) {
        if (!log.isDebugEnabled()) return;
        log.debug("RAG retrieval returned {} chunks", results.size());
        for (int i = 0; i < results.size(); i++) {
            var hit = results.get(i);
            String content = hit.text().replace("\r", "\\r").replace("\n", "\\n");
            log.debug("RAG chunk {}/{} id={} document={} page={} content={}", i + 1, results.size(),
                    hit.source().chunkId(), hit.source().document(), hit.source().page(), content);
        }
    }

    private void fallback(String stage) {
        metrics.counter("rag.retrieval.fallback", "stage", stage).increment();
    }

    private <T> T timed(String stage, Supplier<T> work) {
        return metrics.timer("rag.retrieval.duration", "stage", stage).record(work);
    }
}
