package com.phungvanlong.trektoeic.exam.dto.response;

import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyAttemptItemResponse {

    private Long attemptId;
    private Long testId;
    private String testCode;
    private String testTitle;
    private String series;
    private AttemptMode mode;
    private AttemptStatus status;
    private Integer listeningScore;
    private Integer readingScore;
    private Integer totalScore;
    private Integer totalCorrect;
    private Integer totalQuestions;
    private Integer timeSpentSeconds;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
}
