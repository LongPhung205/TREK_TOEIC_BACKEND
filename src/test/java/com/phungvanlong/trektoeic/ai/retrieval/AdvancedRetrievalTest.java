package com.phungvanlong.trektoeic.ai.retrieval;

import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.ai.generation.MuseAiService;
import com.phungvanlong.trektoeic.ai.generation.MuseQueryRewriteResponse;
import com.phungvanlong.trektoeic.ai.config.RagConfig;
import com.phungvanlong.trektoeic.ai.embedding.CohereEmbeddings;
import com.phungvanlong.trektoeic.ai.reranking.RerankingService;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class AdvancedRetrievalTest {
    private static MuseQueryRewriteResponse rewriteResponse(String intent, String category, String query) {
        var response = new MuseQueryRewriteResponse();
        response.setIntent(intent);
        response.setCategoryHint(category);
        response.setRetrievalQuery(query);
        return response;
    }

    private static VectorStore.Hit hit(long id) {
        return new VectorStore.Hit(new VectorStore.Source(id, "toeic.md", null), "text " + id);
    }

    @Test
    void fusionRewardsOverlapAndBreaksTiesById() {
        var first = hit(5);
        var second = hit(2);
        var shared = hit(9);
        assertEquals(List.of(shared, second, first),
                HybridRetriever.fuse(List.of(first, shared), List.of(second, shared)));
        assertEquals(List.of(first), HybridRetriever.fuse(List.of(first, first), List.of()));
        assertEquals(List.of(), HybridRetriever.fuse(List.of(), List.of()));
    }

    @Test
    void identifierExtractionKeepsExamAndQuestionAnchorsInOriginalOrder() {
        assertEquals("ETS 2026 Test 1 Part 7 Câu 200",
                QueryRewriter.identifierQuery("Explain ETS 2026 Test 1 Part 7 Câu 200, please"));
        assertEquals("Question 200 ETS 2026 Test 1 Part 7",
                QueryRewriter.identifierQuery("Question 200 in ETS 2026 Test 1 Part 7"));
    }

    @Test
    void rewriteFallsBackToOriginalWhenItDropsExamIdentifiers() {
        String original = "Explain ETS 2026 Test 1 Part 7 Câu 200";
        var model = mock(MuseAiService.class);
        when(model.rewriteQuery(anyString(), anyString(), eq(original), any()))
                .thenReturn(rewriteResponse("TOEIC_EXPLANATION", "READING", "explain the reading passage"));

        var analysis = new QueryRewriter(model).analyze(original, "[]");

        assertEquals(original, analysis.query());
        assertTrue(analysis.fallback());
    }

    @Test
    void fusionCombinesThreeRankedBranches() {
        var vector = hit(5);
        var rawKeyword = hit(2);
        var identifierKeyword = hit(9);
        var shared = hit(12);

        assertEquals(List.of(shared, rawKeyword, vector, identifierKeyword),
                HybridRetriever.fuseBranches(List.of(
                        List.of(vector, shared), List.of(rawKeyword, shared), List.of(identifierKeyword, shared))));
    }

    @Test
    void usesOriginalWhenRewriteDropsChoicesAndFallsBackToFilteredRrf() {
        String original = "Choose a verb. A. is B. are";
        var model = mock(MuseAiService.class);
        when(model.rewriteQuery(anyString(), anyString(), eq(original), any()))
                .thenReturn(rewriteResponse("TOEIC_EXPLANATION", "GRAMMAR", "choose verb"));
        var embeddings = mock(CohereEmbeddings.class);
        var store = mock(VectorStore.class);
        var rerank = mock(RerankingService.class);
        var filter = new MetadataFilter(MetadataFilter.Category.GRAMMAR);
        var hit = hit(1);
        float[] vector = {1};
        when(embeddings.query(original)).thenReturn(vector);
        when(store.search(vector, 0.45, filter, 20, null, 1024)).thenReturn(List.of());
        when(store.keywordSearch(original, filter, 20, null, 1024)).thenReturn(List.of(hit));
        when(rerank.rank(original, List.of(hit), null)).thenThrow(new IllegalStateException());
        var metrics = new SimpleMeterRegistry();
        try {
            var service = new RetrievalService(new QueryRewriter(model), embeddings, store,
                    new RagConfig.Retrieval(0.45, true, null), rerank, metrics);
            assertEquals(List.of(hit), service.retrieve(original, filter));
            assertEquals(1, metrics.counter("rag.retrieval.fallback", "stage", "rerank").count());
        } finally {
            metrics.close();
        }
        verify(model, times(1)).rewriteQuery(anyString(), anyString(), eq(original), any());
        verify(embeddings, never()).query("choose verb");
    }

    @Test
    void identifierKeywordBranchRetainsExactChunkWithoutAnotherEmbeddingCall() {
        String original = "Explain ETS 2026 Test 1 Part 7 Câu 200";
        String identifiers = "ETS 2026 Test 1 Part 7 Câu 200";
        var model = mock(MuseAiService.class);
        when(model.rewriteQuery(anyString(), anyString(), eq(original), any()))
                .thenReturn(rewriteResponse("TOEIC_EXPLANATION", "READING", "explain the passage"));
        var embeddings = mock(CohereEmbeddings.class);
        var store = mock(VectorStore.class);
        var rerank = mock(RerankingService.class);
        var unrelated = hit(1);
        var target = hit(2);
        float[] vector = {1};
        when(embeddings.query(original)).thenReturn(vector);
        when(store.search(vector, 0.45, null, 20, null, 1024)).thenReturn(List.of());
        when(store.keywordSearch(original, null, 20, null, 1024)).thenReturn(List.of(unrelated));
        when(store.keywordSearch(identifiers, null, 20, null, 1024)).thenReturn(List.of(target));
        when(rerank.rank(eq(original), anyList(), isNull())).thenAnswer(invocation -> {
            List<VectorStore.Hit> candidates = invocation.getArgument(1);
            assertTrue(candidates.contains(target));
            return candidates;
        });
        var metrics = new SimpleMeterRegistry();
        try {
            var service = new RetrievalService(new QueryRewriter(model), embeddings, store,
                    new RagConfig.Retrieval(0.45, true, null), rerank, metrics);

            assertTrue(service.retrieve(original, null).contains(target));
            assertEquals(1, metrics.summary("rag.retrieval.candidates", "branch", "keyword_identifiers")
                    .takeSnapshot().count());
        } finally {
            metrics.close();
        }
        verify(embeddings, times(1)).query(original);
        verify(embeddings, never()).query(identifiers);
        verify(store).keywordSearch(identifiers, null, 20, null, 1024);
    }
}
