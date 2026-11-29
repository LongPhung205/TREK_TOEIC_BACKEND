package com.phungvanlong.trektoeic.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.ai.context.CitationBuilder;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.validation.GroundingValidator;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GroundingValidatorTest {
    @Test
    void checksSourceAndQuoteBeforeRenderingCitation() throws Exception {
        var json = new ObjectMapper();
        var source = new VectorStore.Source(2, "test.md", 3);
        var context = List.of(new VectorStore.Hit(source, "An invoice is a bill."));
        String draft = """
                {"claims":[{"text":"An invoice is a bill.","citations":[{"chunkId":2,"quote":"invoice is a bill"}]}]}
                """;
        var claims = GroundingValidator.validate(json.readTree(draft), context).orElseThrow();
        assertEquals(List.of(source), CitationBuilder.build(claims, context).sources());
        assertEquals("An invoice is a bill. [1]", CitationBuilder.build(claims, context).answer());
        assertTrue(GroundingValidator.validate(json.readTree(draft.replace(":2,", ":9,")), context).isEmpty());
        assertTrue(GroundingValidator.validate(json.readTree(draft.replace("invoice is a bill", "invented")), context).isEmpty());
        assertFalse(GroundingValidator.supported(json.readTree("{\"supported\":[false]}"), 1));
        assertFalse(GroundingValidator.supported(json.readTree("{\"supported\":[true]}"), 2));
        assertTrue(GroundingValidator.supported(json.readTree("{\"supported\":[true]}"), 1));
    }
}
