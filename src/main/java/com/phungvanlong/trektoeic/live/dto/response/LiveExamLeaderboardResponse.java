package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class LiveExamLeaderboardResponse {
    private Long sessionId;
    private int completedCount;
    private List<Entry> entries;

    @Data
    @Builder
    public static class Entry {
        private int rank;
        private String studentName;
        private int totalCorrect;
        private int totalQuestions;
        private double accuracyPercentage;
        private int timeSpentSeconds;
    }
}
