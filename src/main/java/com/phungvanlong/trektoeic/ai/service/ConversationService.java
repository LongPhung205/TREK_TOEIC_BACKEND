package com.phungvanlong.trektoeic.ai.service;

import java.util.UUID;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.ai.api.dto.response.RagChatResponse;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;

public interface ConversationService {
    RagChatResponse chat(long accountId, UUID conversationId, String question, MetadataFilter filters)
            throws JsonProcessingException;

    void delete(long accountId, UUID conversationId);
}
