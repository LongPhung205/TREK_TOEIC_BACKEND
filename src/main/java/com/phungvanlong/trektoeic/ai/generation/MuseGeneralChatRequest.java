package com.phungvanlong.trektoeic.ai.generation;

import lombok.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextState;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MuseGeneralChatRequest {
    private String question;
    private Object history;
    private ConversationContextState contextState;
    private String conversationIntent;
    private String responseMode;
}
