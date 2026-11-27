package com.phungvanlong.trektoeic.ai.validation;

import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class GroundingValidator {
    private GroundingValidator() {}

    public record Citation(long chunkId, String quote) {}
    public record Claim(String text, List<Citation> citations) {}

    public static Optional<List<Claim>> validate(JsonNode draft, List<VectorStore.Hit> context) {
        if (draft == null || !draft.isObject()) return Optional.empty();
        var claims = draft.path("claims");
        if (!claims.isArray() || claims.isEmpty() || claims.size() > 12) return Optional.empty();
        List<Claim> accepted = new ArrayList<>();
        for (var claim : claims) {
            var text = claim.path("text");
            var refs = claim.path("citations");
            if (!text.isTextual() || text.asText().isBlank() || text.asText().length() > 2000
                    || !refs.isArray() || refs.isEmpty() || refs.size() > 5) return Optional.empty();
            List<Citation> citations = new ArrayList<>();
            for (var ref : refs) {
                var id = ref.path("chunkId");
                var quote = ref.path("quote");
                if (!id.isIntegralNumber() || !id.canConvertToLong() || !quote.isTextual()
                        || quote.asText().isBlank() || quote.asText().length() > 1000
                        || context.stream().noneMatch(hit -> hit.source().chunkId() == id.longValue()
                            && hit.text().contains(quote.asText()))) return Optional.empty();
                citations.add(new Citation(id.longValue(), quote.asText()));
            }
            accepted.add(new Claim(text.asText().strip(), citations));
        }
        return Optional.of(List.copyOf(accepted));
    }

    public static boolean supported(JsonNode verdict, int count) {
        if (verdict == null || !verdict.isObject()) return false;
        var results = verdict.path("supported");
        if (!results.isArray() || results.size() != count) return false;
        for (var result : results) if (!result.isBoolean() || !result.booleanValue()) return false;
        return true;
    }
}
