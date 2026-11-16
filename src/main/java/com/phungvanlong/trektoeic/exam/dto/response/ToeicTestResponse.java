package com.phungvanlong.trektoeic.exam.dto.response;

import com.phungvanlong.trektoeic.exam.enums.TestStatus;
import com.phungvanlong.trektoeic.exam.enums.TestType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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
    private Short testNumber;
    private String audioFullUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime approvedAt;
    private int assignedQuestionsCount;
}
