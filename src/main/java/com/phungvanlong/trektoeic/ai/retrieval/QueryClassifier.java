package com.phungvanlong.trektoeic.ai.retrieval;

import com.fasterxml.jackson.databind.JsonNode;

final class QueryClassifier {
    enum Intent { TOEIC_EXPLANATION, COMPLEX_QUESTION, OTHER }

    record Classification(Intent intent, MetadataFilter.Category categoryHint) {}

    static Classification parse(JsonNode result) {
        var intent = Intent.valueOf(result.path("intent").asText());
        var hint = result.path("categoryHint");
        return new Classification(intent, hint.isMissingNode() || hint.isNull()
                ? null : MetadataFilter.Category.valueOf(hint.asText()));
    }
}
