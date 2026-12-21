package com.phungvanlong.trektoeic.ai.api.dto.response;

import lombok.*;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagChatResponse {
    private String answer;
    private List<CitationResponse> sources;
    private UUID conversationId;
    private AnswerExplanationResponse explanation;
    private List<RetrievedChunkResponse> retrievedChunks;

    public RagChatResponse(String answer, List<CitationResponse> sources, UUID conversationId) {
        this(answer, sources, conversationId, null, null);
    }

    public RagChatResponse(String answer, List<CitationResponse> sources, UUID conversationId,
                           AnswerExplanationResponse explanation) {
        this(answer, sources, conversationId, explanation, null);
    }
}
