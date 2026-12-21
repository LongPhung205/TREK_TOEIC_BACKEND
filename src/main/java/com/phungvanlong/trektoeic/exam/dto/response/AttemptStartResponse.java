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
public class AttemptStartResponse {

    private Long attemptId;
    private Long testId;
    private String testCode;
    private String testTitle;
    private AttemptMode mode;
    private Integer durationSeconds;
    private Integer remainingSeconds;
    private LocalDateTime startedAt;
    private Integer totalQuestions;
    private List<ExamQuestionItemResponse> questions;
}
