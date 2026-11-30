package com.phungvanlong.trektoeic.ai.generation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextState;
import lombok.Data;
import lombok.NoArgsConstructor;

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
