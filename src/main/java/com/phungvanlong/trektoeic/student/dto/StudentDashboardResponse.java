package com.phungvanlong.trektoeic.student.dto;

import lombok.*;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class StudentDashboardResponse {
    String studentName;
    String avatarUrl;
    Integer targetScore;
    Integer currentScore;
    Long latestFullTestAttemptId;
    String latestFullTestTitle;
    Integer streakDays;
    Long practiceMinutes;
    Long completedPracticeCount;
    Integer planProgressPercent;
    Integer planCompletedDays;
    Integer planTargetDays;
    Long activePlanId;
    String recommendation;
    List<Task> tasks;

    @Value @Builder
    public static class Task {
        String title;
        String detail;
        String status;
        String route;
    }
}
