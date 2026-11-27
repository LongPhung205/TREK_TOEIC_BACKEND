package com.phungvanlong.trektoeic.ai.context;

import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.generation.AnswerExplanation;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.validation.GroundingValidator.Claim;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

public final class CitationBuilder {
    private CitationBuilder() {}

    public static RagAssistant.Answer build(List<Claim> claims, List<VectorStore.Hit> hits) {
        return build(claims, hits, null);
    }

    public static RagAssistant.Answer build(List<Claim> claims, List<VectorStore.Hit> hits,
                                            AnswerExplanation explanation) {
        var numbers = new LinkedHashMap<Long, Integer>();
        var sources = new ArrayList<VectorStore.Source>();
        String answer = claims.stream().map(claim -> {
            String references = claim.citations().stream().mapToLong(ref -> ref.chunkId()).distinct().mapToObj(id -> {
                int number = register(id, hits, numbers, sources);
                return "[" + number + "]";
            }).collect(Collectors.joining(" "));
            return claim.text() + " " + references;
        }).collect(Collectors.joining("\n\n"));
        if (explanation != null) {
            explanation.correctExplanation().evidence().forEach(evidence -> register(evidence.chunkId(), hits, numbers, sources));
            explanation.optionAnalysis().forEach(option -> option.evidence().forEach(
                    evidence -> register(evidence.chunkId(), hits, numbers, sources)));
        }
        return new RagAssistant.Answer(answer, List.copyOf(sources), explanation);
    }

    private static int register(long id, List<VectorStore.Hit> hits, LinkedHashMap<Long, Integer> numbers,
                                List<VectorStore.Source> sources) {
        return numbers.computeIfAbsent(id, key -> {
            sources.add(hits.stream().filter(hit -> hit.source().chunkId() == key)
                    .findFirst().orElseThrow().source());
            return sources.size();
        });
    }
}
