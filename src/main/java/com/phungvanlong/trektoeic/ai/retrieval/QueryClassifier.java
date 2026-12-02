package com.phungvanlong.trektoeic.ai.retrieval;

import com.phungvanlong.trektoeic.ai.generation.MuseQueryRewriteResponse;

final class QueryClassifier {
    enum Intent { TOEIC_EXPLANATION, COMPLEX_QUESTION, OTHER }

    record Classification(Intent intent, MetadataFilter.Category categoryHint) {}

    static Classification parse(MuseQueryRewriteResponse result) {
        if (result == null || result.getIntent() == null || result.getIntent().isBlank()) {
            throw new IllegalArgumentException("Muse query rewrite response is missing intent");
        }
        var intent = Intent.valueOf(result.getIntent());
        String hint = result.getCategoryHint();
        return new Classification(intent, hint == null || hint.isBlank()
                ? null : MetadataFilter.Category.valueOf(hint));
    }
}
