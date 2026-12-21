package com.phungvanlong.trektoeic.ai.memory;

import lombok.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;

@Data
@NoArgsConstructor
public class ConversationContextState {
    private String exam;
    private String seriesCode;
    private Integer year;
    private Integer testNumber;
    private Integer partNumber;
    private List<Integer> questionNumbers = new ArrayList<>();
    private String currentIntent;
    private String topic;
    private ActiveContext activeContext = new ActiveContext();

    @Data
    @NoArgsConstructor
    public static class ActiveContext {
        private String contextId;
        private String status = "ACTIVE";
        private String resolutionStatus = "NOT_FOUND";
        private QuestionReference questionReference = new QuestionReference();
        private String correctAnswer;
        private List<String> discussedOptions = new ArrayList<>();
        private List<String> currentTargetOptions = new ArrayList<>();
        private List<Long> sourceChunkIds = new ArrayList<>();
        private Map<Long, String> sourceContentHashes = new LinkedHashMap<>();
        private Map<String, VerifiedFact> verifiedFacts = new LinkedHashMap<>();
        private Instant createdAt;
        private Instant updatedAt;
    }

    @Data
    @NoArgsConstructor
    public static class VerifiedFact {
        private String optionText;
        private String keyStatus;
    }

    @Data
    @NoArgsConstructor
    public static class QuestionReference {
        private String exam;
        private String seriesCode;
        private Integer year;
        private Integer testNumber;
        private Integer partNumber;
        private Integer questionNumber;
    }
}
