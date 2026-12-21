package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.question.enums.TestType;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentExamTestItemResponse {

    private Long id;
    private String testCode;
    private String title;
    private String titleVi;
    private TestType testType;
    private Short targetPart;
    private Short totalQuestions;
    private Short durationMinutes;
    private Short targetScore;
    private String series;
    private Long seriesId;
    private String imageUrl;
    private Short testNumber;
    private Long totalCompletedAttempts;
    private Boolean hasCompletedByMe;
    private Boolean hasInProgressByMe;
    private Long inProgressAttemptId;
    private LocalDateTime createdAt;
}
