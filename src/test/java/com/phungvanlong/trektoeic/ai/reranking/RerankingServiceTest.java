package com.phungvanlong.trektoeic.ai.reranking;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.scoring.ScoringModel;
import org.junit.jupiter.api.Test;

class RerankingServiceTest {
    private static VectorStore.Hit hit(long id) {
        return new VectorStore.Hit(new VectorStore.Source(id, id + ".md", null), "document " + id);
    }

    @Test
    void mapsScoresToSubmittedDocumentsAndReturnsTopFiveInScoreOrder() {
        var model = mock(ScoringModel.class);
        var hits = List.of(hit(0), hit(1), hit(2), hit(3), hit(4), hit(5), hit(6));
        when(model.scoreAll(anyList(), eq("question")))
                .thenReturn(Response.from(List.of(0.2, 0.7, 0.4, 0.9, 0.5, 0.8, 0.1)));
        var service = new RerankingService(model);

        assertEquals(List.of(hits.get(3), hits.get(5), hits.get(1), hits.get(4), hits.get(2)),
                service.rank("question", hits, null));
        assertEquals(List.of(hits.get(3), hits.get(5), hits.get(1)),
                service.rank("question", hits, 0.7));
    }

    @Test
    void emptyCandidatesDoNotCallProviderAndInvalidScoresFailClosed() {
        var model = mock(ScoringModel.class);
        var service = new RerankingService(model);
        assertEquals(List.of(), service.rank("question", List.of(), null));
        verifyNoInteractions(model);

        when(model.scoreAll(anyList(), eq("question"))).thenReturn(Response.from(List.of(Double.NaN)));
        assertThrows(IllegalStateException.class, () -> service.rank("question", List.of(hit(1)), null));
    }
}
