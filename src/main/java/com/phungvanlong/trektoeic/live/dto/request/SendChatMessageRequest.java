package com.phungvanlong.trektoeic.live.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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

