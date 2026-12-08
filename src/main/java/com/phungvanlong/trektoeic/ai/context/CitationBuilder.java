package com.phungvanlong.trektoeic.ai.context;

import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public final class CitationBuilder {
    private CitationBuilder() {}

    public record Citation(long chunkId, String quote) {}
    public record Claim(String claimId, String text, String claimType, List<Citation> citations) {
        public Claim(String text, List<Citation> citations) {
            this(null, text, "SOURCE_FACT", citations);
        }
    }

    public static RagAssistant.Answer build(List<Claim> claims, List<VectorStore.Hit> hits) {
        return build(claims, hits, null);
    }

    public static RagAssistant.Answer build(List<Claim> claims, List<VectorStore.Hit> hits,
                                            AnswerExplanation explanation) {
        var numbers = new LinkedHashMap<Long, Integer>();
        var sources = new ArrayList<VectorStore.Source>();
        String answer = claims.stream().map(claim -> {
            String references = claim.citations().stream().mapToLong(Citation::chunkId).distinct()
                    .mapToObj(id -> register(id, hits, numbers, sources))
                    .filter(number -> number != null).map(number -> "[" + number + "]")
                    .collect(Collectors.joining(" "));
            return claim.text() + " " + references;
        }).collect(Collectors.joining("\n\n"));
        if (explanation != null) {
            if (explanation.correctExplanation() != null && explanation.correctExplanation().evidence() != null) {
                explanation.correctExplanation().evidence().forEach(
                        evidence -> register(evidence.chunkId(), hits, numbers, sources));
            }
            if (explanation.optionAnalysis() != null) {
                explanation.optionAnalysis().stream().filter(Objects::nonNull)
                        .filter(option -> option.evidence() != null).forEach(option -> option.evidence().forEach(
                                evidence -> register(evidence.chunkId(), hits, numbers, sources)));
            }
        }
        return new RagAssistant.Answer(answer, List.copyOf(sources), explanation);
    }

    private static Integer register(long id, List<VectorStore.Hit> hits, LinkedHashMap<Long, Integer> numbers,
                                    List<VectorStore.Source> sources) {
        if (hits.stream().noneMatch(hit -> hit.source().chunkId() == id)) return null;
        return numbers.computeIfAbsent(id, key -> {
            sources.add(hits.stream().filter(hit -> hit.source().chunkId() == key).findFirst().orElseThrow().source());
            return sources.size();
        });
    }
}
