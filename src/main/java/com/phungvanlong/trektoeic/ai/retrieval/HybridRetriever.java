package com.phungvanlong.trektoeic.ai.retrieval;

import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public final class HybridRetriever {
    public static final int MAX_RERANK_CANDIDATES = 20;

    private HybridRetriever() {}

    private record Ranked(VectorStore.Hit hit, double score) {}

    public static List<VectorStore.Hit> fuse(List<VectorStore.Hit> vector, List<VectorStore.Hit> keyword) {
        return fuseBranches(List.of(vector, keyword));
    }

    public static List<VectorStore.Hit> fuseBranches(List<List<VectorStore.Hit>> branches) {
        Map<Long, Ranked> ranks = new HashMap<>();
        branches.forEach(branch -> accumulate(ranks, branch));
        return ranks.values().stream()
                .sorted(Comparator.comparingDouble(Ranked::score).reversed()
                        .thenComparingLong(rank -> rank.hit().source().chunkId()))
                .limit(MAX_RERANK_CANDIDATES).map(Ranked::hit).toList();
    }

    private static void accumulate(Map<Long, Ranked> ranks, List<VectorStore.Hit> hits) {
        var seen = new HashSet<Long>();
        for (int i = 0; i < hits.size(); i++) {
            var hit = hits.get(i);
            long id = hit.source().chunkId();
            if (!seen.add(id)) continue;
            double score = 1.0 / (61 + i);
            ranks.merge(id, new Ranked(hit, score), (a, b) -> new Ranked(a.hit(), a.score() + b.score()));
        }
    }
}
