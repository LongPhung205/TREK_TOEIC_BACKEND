package com.phungvanlong.trektoeic.ai.service;

import com.phungvanlong.trektoeic.ai.api.dto.response.RagChatResponse;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;

public interface RagService {
    RagChatResponse chat(String question, MetadataFilter filters);
}
