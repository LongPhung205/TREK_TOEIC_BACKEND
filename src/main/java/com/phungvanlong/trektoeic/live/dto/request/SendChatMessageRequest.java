package com.phungvanlong.trektoeic.live.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendChatMessageRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String content;

    @Builder.Default
    private String messageType = "TEXT";

    private String attachmentUrl;
}

