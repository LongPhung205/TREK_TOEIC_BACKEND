package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttemptReviewResponse {

    private Long attemptId;
    private Long testId;
    private String testCode;
    private String testTitle;
    private AttemptMode mode;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private Integer timeSpentSeconds;
    private Integer listeningScore;
    private Integer readingScore;
    private Integer totalScore;
    private List<QuestionReviewItemResponse> questions;
}
