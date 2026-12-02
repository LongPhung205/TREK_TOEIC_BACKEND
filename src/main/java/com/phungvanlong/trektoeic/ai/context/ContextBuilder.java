package com.phungvanlong.trektoeic.ai.context;

import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;

public final class ContextBuilder {
    private ContextBuilder() {}

    public static List<VectorStore.Hit> bounded(List<VectorStore.Hit> hits) {
        return select(hits, 8);
    }

    public static List<VectorStore.Hit> best(List<VectorStore.Hit> hits) {
        return select(hits, 1);
    }

    private static List<VectorStore.Hit> select(List<VectorStore.Hit> hits, int maxChunks) {
        var seen = new HashSet<Long>();
        var selected = new ArrayList<VectorStore.Hit>();
        int remaining = 8000;
        for (var hit : hits) {
            if (selected.size() == maxChunks || remaining == 0) break;
            if (!seen.add(hit.source().chunkId()) || hit.text().isBlank()) continue;
            String text = prefix(hit.text(), remaining);
            if (!text.isBlank()) selected.add(new VectorStore.Hit(hit.source(), text));
            remaining -= text.length();
        }
        return List.copyOf(selected);
    }

    public static String prefix(String text, int max) {
        int end = Math.min(text.length(), max);
        if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) end--;
        return text.substring(0, end);
    }
}
