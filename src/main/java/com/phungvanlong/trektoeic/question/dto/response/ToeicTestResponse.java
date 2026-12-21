package com.phungvanlong.trektoeic.question.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ToeicTestResponse {
    private Long id;
    private String testCode;
    private String title;
    private String titleVi;
    private TestType testType;
    private Short targetPart;
    private Short totalQuestions;
    private Short durationMinutes;
    private Short targetScore;
    private TestStatus status;
    private Long createdById;
    private String createdByName;
    private Long approvedById;
    private String approvedByName;
    private String rejectionReason;
    private String series;
    private Long seriesId;
    private String imageUrl;
    private String seriesImageUrl;
    private Short testNumber;
    private String audioFullUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime approvedAt;
    private int assignedQuestionsCount;
}
