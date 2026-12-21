package com.phungvanlong.trektoeic.ai;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import com.phungvanlong.trektoeic.ai.context.CitationBuilder;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CitationBuilderTest {

    @Test
    void rendersClaimCitationFromRetrievedContext() {
        var source = new VectorStore.Source(2, "test.md", 3);
        var context = List.of(new VectorStore.Hit(source, "An invoice is a bill."));
        var claims = List.of(new CitationBuilder.Claim("An invoice is a bill.",
                List.of(new CitationBuilder.Citation(2, "invoice is a bill"))));

        var answer = CitationBuilder.build(claims, context);

        assertEquals(List.of(source), answer.sources());
        assertEquals("An invoice is a bill. [1]", answer.answer());
    }
}
