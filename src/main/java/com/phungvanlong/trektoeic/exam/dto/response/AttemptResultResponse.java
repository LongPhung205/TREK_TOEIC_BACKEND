package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * High-level score summary and part breakdown for TT04.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttemptResultResponse {

    private Long attemptId;
    private Long testId;
    private String testCode;
    private String testTitle;
    private AttemptMode mode;
    private AttemptStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private Integer timeSpentSeconds;
    private Integer totalQuestions;
    private Integer totalCorrect;
    private Integer listeningCorrect;
    private Integer readingCorrect;
    private Integer listeningScore;
    private Integer readingScore;
    private Integer totalScore;
    private Double overallAccuracyPercentage;
    private List<PartStatDto> partStats;
}
