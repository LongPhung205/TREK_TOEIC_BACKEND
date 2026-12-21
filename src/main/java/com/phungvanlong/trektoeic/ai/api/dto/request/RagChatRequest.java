package com.phungvanlong.trektoeic.ai.api.dto.request;

import lombok.*;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagChatRequest {
    @NotBlank
    @Size(max = 2000)
    private String question;

    private MetadataFilter filters;
    private UUID conversationId;
}
