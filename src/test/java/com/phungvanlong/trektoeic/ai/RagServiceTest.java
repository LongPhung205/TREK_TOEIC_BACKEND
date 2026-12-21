package com.phungvanlong.trektoeic.ai;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.exception.RagUnavailableException;
import com.phungvanlong.trektoeic.ai.generation.AnswerGenerator;
import com.phungvanlong.trektoeic.ai.ingestion.DocumentIndexer;
import com.phungvanlong.trektoeic.ai.ingestion.DocumentChunker;
import com.phungvanlong.trektoeic.ai.ingestion.DocumentParser;
import com.phungvanlong.trektoeic.ai.embedding.CohereEmbeddings;
import com.phungvanlong.trektoeic.ai.retrieval.RetrievalService;
import com.phungvanlong.trektoeic.ai.retrieval.QueryRewriter;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.config.RagConfig;
import com.phungvanlong.trektoeic.ai.generation.MuseAiService;
import com.phungvanlong.trektoeic.ai.generation.MuseQueryRewriteResponse;
import com.phungvanlong.trektoeic.ai.reranking.RerankingService;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RagServiceTest {
    private final VectorStore store = mock(VectorStore.class);
    private final CohereEmbeddings cohere = mock(CohereEmbeddings.class);
    private final AnswerGenerator generator = mock(AnswerGenerator.class);
    private final MuseAiService contributor = mock(MuseAiService.class);
    private final MuseAiService queryRewriter = mock(MuseAiService.class);
    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();
    private final RagAssistant rag = new RagAssistant(new RetrievalService(
            new QueryRewriter(queryRewriter), cohere, store, new RagConfig.Retrieval(0.45, false, null),
            mock(RerankingService.class), new SimpleMeterRegistry()), generator, metrics);
    private final DocumentIndexer indexer = new DocumentIndexer(cohere, store, contributor);

    @Test
    void malformedContributorResponseFallsBackAndSkipsStandardWithoutSources() {
        String question = "What does 'invoice' mean?";
        float[] vector = {1};
        when(contributor.completeText(anyString())).thenReturn("not JSON");
        when(cohere.query(question)).thenReturn(vector);
        when(store.search(vector, 0.45, null, 5, null, CohereEmbeddings.DIMENSION)).thenReturn(List.of());

        assertTrue(rag.answer(question).sources().isEmpty());
        verify(cohere).query(question);
        verifyNoInteractions(generator);
        assertEquals(1, metrics.counter("rag.generation.outcome", "status", "no_sources").count());
    }

    @Test
    void missesAfterRewriteRetryOriginalAndReturnOnlyRetrievedSources() {
        String question = "What does 'invoice' mean?";
        float[] revised = {1};
        float[] original = {2};
        var source = new VectorStore.Source(5, "vocabulary.md", null);
        when(contributor.completeText(anyString())).thenReturn("""
                {"intent":"TOEIC_EXPLANATION","retrievalQuery":"invoice definition"}
                """);
        var rewritten = new MuseQueryRewriteResponse();
        rewritten.setIntent("TOEIC_EXPLANATION");
        rewritten.setRetrievalQuery("invoice definition");
        when(queryRewriter.rewriteQuery(anyString(), anyString(), eq(question), any())).thenReturn(rewritten);
        when(cohere.query("invoice definition")).thenReturn(revised);
        when(cohere.query(question)).thenReturn(original);
        when(store.search(revised, 0.45, null, 5, null, CohereEmbeddings.DIMENSION)).thenReturn(List.of());
        when(store.search(original, 0.45, null, 5, null, CohereEmbeddings.DIMENSION))
                .thenReturn(List.of(new VectorStore.Hit(source, "An invoice is a bill.")));
        var expected = new RagAssistant.Answer("It means a bill. [1]", List.of(source));
        when(generator.generate(eq(question), eq("[]"), anyList())).thenReturn(Optional.of(expected));

        var result = rag.answer(question);

        assertEquals(expected, result);
        assertEquals(1, metrics.counter("rag.generation.outcome", "status", "accepted").count());
        verify(generator).generate(eq(question), eq("[]"), argThat(hits ->
                hits.size() == 1 && hits.get(0).text().contains("An invoice is a bill.")));
    }

    @Test
    void duplicateUploadDoesNotCallProviders() {
        when(store.find(anyString())).thenReturn(7L);
        when(store.embeddingContract(7L)).thenReturn(new VectorStore.EmbeddingContract("embed-v4.0", 1024));
        when(cohere.modelName()).thenReturn("embed-v4.0");
        assertEquals(7L, indexer.ingest("grammar.txt", "Example text".getBytes(StandardCharsets.UTF_8)));
        verifyNoInteractions(contributor);
        verify(cohere).modelName();
        verifyNoMoreInteractions(cohere);
    }

    @Test
    void duplicateContentIsReembeddedWhenStoredModelDoesNotMatch() {
        byte[] file = "Example TOEIC text.".getBytes(StandardCharsets.UTF_8);
        when(store.find(anyString())).thenReturn(7L);
        when(store.embeddingContract(7L)).thenReturn(new VectorStore.EmbeddingContract("embed-v3.0", 1024));
        when(cohere.modelName()).thenReturn("embed-v4.0");
        when(contributor.completeText(anyString())).thenThrow(new IllegalStateException("optional classifier unavailable"));
        when(cohere.documents(anyList())).thenReturn(List.of(new float[CohereEmbeddings.DIMENSION]));
        when(store.save(anyString(), anyString(), anyString(), anyList(), anyList(), eq("embed-v4.0"), eq(1024)))
                .thenReturn(7L);

        assertEquals(7L, indexer.ingest("grammar.txt", file));
        verify(cohere).documents(anyList());
        verify(store).save(anyString(), eq("grammar.txt"), eq("OTHER"), anyList(), anyList(), eq("embed-v4.0"), eq(1024));
    }

    @Test
    void embeddingFailureDoesNotWriteDocument() {
        when(store.find(anyString())).thenReturn(null);
        when(contributor.completeText(anyString())).thenThrow(new RagUnavailableException());
        when(cohere.documents(anyList())).thenThrow(new RagUnavailableException());
        assertThrows(RagUnavailableException.class,
                () -> indexer.ingest("grammar.txt", "Example text.".getBytes(StandardCharsets.UTF_8)));
        verify(store, never()).save(anyString(), anyString(), anyString(), anyList(), anyList(), anyString(), anyInt());
    }

    @Test
    void shortPassagesStayTogetherAndPreservePage() {
        var pages = List.of(new DocumentParser.Passage(3, "Invoices show costs. Birds build nests."));
        var chunks = DocumentChunker.split(pages);
        assertEquals(List.of(new DocumentParser.Passage(3, "Invoices show costs. Birds build nests.")), chunks);
    }

    @Test
    void chunkingBoundsLengthAndCarriesOverlapAcrossBoundaries() {
        String text = "Câu hỏi kiểm tra từ vựng trong ngữ cảnh công việc. ".repeat(120);
        var chunks = DocumentChunker.split(List.of(new DocumentParser.Passage(4, text)));

        assertTrue(chunks.size() > 1);
        assertTrue(chunks.stream().allMatch(chunk -> chunk.text().length() <= DocumentChunker.MAX_CHARS));
        assertTrue(chunks.stream().allMatch(chunk -> chunk.page() == 4));
        for (int i = 1; i < chunks.size(); i++) {
            String previous = chunks.get(i - 1).text();
            String current = chunks.get(i).text();
            int overlap = Math.min(DocumentChunker.OVERLAP_CHARS, current.length());
            while (overlap > 0 && !previous.endsWith(current.substring(0, overlap))) overlap--;
            assertTrue(overlap >= DocumentChunker.OVERLAP_CHARS - 20, "missing overlap at chunk " + i);
        }
    }
}
