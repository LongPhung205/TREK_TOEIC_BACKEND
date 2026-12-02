package com.phungvanlong.trektoeic.ai.retrieval;

public record MetadataFilter(Category category) {
    public enum Category { GRAMMAR, VOCABULARY, LISTENING, READING, TEST_STRATEGY, OTHER }

    public String categoryName() {
        return category == null ? null : category.name();
    }
}
