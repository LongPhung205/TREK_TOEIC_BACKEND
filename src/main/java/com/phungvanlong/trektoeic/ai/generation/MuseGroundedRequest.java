package com.phungvanlong.trektoeic.ai.generation;

import lombok.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore;
import com.phungvanlong.trektoeic.ai.memory.ConversationContextState;
import com.phungvanlong.trektoeic.ai.orchestration.OptionReferenceResolver;

@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MuseGroundedRequest {
    private String question;
    private Object history;
    private List<VectorStore.Hit> sources = new ArrayList<>();
    private ConversationContextState contextState;
    private String requestType;
    private String conversationIntent;
    private List<String> targetOptions = new ArrayList<>();
    private List<Integer> contextQuestionNumbers = new ArrayList<>();
    private OptionReferenceResolver.Resolution optionReference;
    private String responseMode;
}
