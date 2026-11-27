package com.phungvanlong.trektoeic.ai.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.ai.api.dto.response.CitationResponse;
import com.phungvanlong.trektoeic.ai.api.dto.response.AnswerExplanationResponse;
import com.phungvanlong.trektoeic.ai.api.dto.response.RetrievedChunkResponse;
import com.phungvanlong.trektoeic.ai.api.dto.response.RagChatResponse;
import com.phungvanlong.trektoeic.ai.memory.ConversationMemoryService;
import com.phungvanlong.trektoeic.ai.orchestration.ConversationAssistant;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;
import com.phungvanlong.trektoeic.ai.service.ConversationService;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class ConversationServiceImpl implements ConversationService {
    private final ConversationAssistant assistant;
    private final ConversationMemoryService memory;

    public ConversationServiceImpl(ConversationAssistant assistant, ConversationMemoryService memory) {
        this.assistant = assistant;
        this.memory = memory;
    }

    @Override
    public RagChatResponse chat(long accountId, UUID conversationId, String question, MetadataFilter filters)
            throws JsonProcessingException {
        var reply = assistant.answer(accountId, conversationId, question, filters);
        var citations = reply.sources().stream().map(source -> new CitationResponse(
                source.chunkId(), source.document(), source.page())).toList();
        var chunks = reply.retrievedChunks().stream().map(hit -> new RetrievedChunkResponse(
                hit.source().chunkId(), hit.source().document(), hit.source().page(), hit.text())).toList();
        return new RagChatResponse(reply.answer(), citations, reply.conversationId(),
                AnswerExplanationResponse.from(reply.explanation()), chunks);
    }

    @Override
    public void delete(long accountId, UUID conversationId) {
        memory.delete(accountId, conversationId);
    }
}
