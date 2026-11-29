package com.phungvanlong.trektoeic.ai.service.impl;

import com.phungvanlong.trektoeic.ai.api.dto.response.CitationResponse;
import com.phungvanlong.trektoeic.ai.api.dto.response.AnswerExplanationResponse;
import com.phungvanlong.trektoeic.ai.api.dto.response.RagChatResponse;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.orchestration.RagAssistant;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;
import com.phungvanlong.trektoeic.ai.service.RagService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class RagServiceImpl implements RagService {
    private final RagAssistant assistant;

    public RagServiceImpl(RagAssistant assistant) {
        this.assistant = assistant;
    }

    @Override
    public RagChatResponse chat(String question, MetadataFilter filters) {
        var answer = assistant.answer(question, filters);
        return new RagChatResponse(answer.answer(), mapSources(answer.sources()), null,
                AnswerExplanationResponse.from(answer.explanation()));
    }

    private static List<CitationResponse> mapSources(List<VectorStore.Source> sources) {
        return sources.stream().map(source -> new CitationResponse(
                source.chunkId(), source.document(), source.page())).toList();
    }
}
