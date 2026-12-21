package com.phungvanlong.trektoeic.teacher.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAnalyticsResponse {

    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String studentPhone;
    private String className;
    private Integer entryTestScore;
    private Integer targetScore;
    private Integer currentEstimatedScore;
    private Double attendanceRate;
    private Double homeworkCompletionRate;

    // Radar Chart Data: Part 1 - Part 7 accuracy
    private List<PartAccuracyDto> partAccuracies;

    // Error taxonomy / common errors
    private List<String> topWeaknesses;

    // Line Chart Data: Weekly score growth
    private List<ScoreHistoryItemDto> scoreHistory;

    // Recent Homework Submissions
    private List<HomeworkSubmissionResponse> recentHomework;

    // Teacher evaluations
    private List<StudentEvaluationResponse> evaluations;
}

