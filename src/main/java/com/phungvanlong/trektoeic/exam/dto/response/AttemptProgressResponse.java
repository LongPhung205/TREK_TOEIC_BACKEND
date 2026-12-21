package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.exam.dto.request.StudentAnswerDto;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Resumed progress returned when student reconnects or refreshes the page (F5).
 * remainingSeconds is calculated server-side based on startedAt and duration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttemptProgressResponse {

    private Long attemptId;
    private Long testId;
    private String testCode;
    private String testTitle;
    private AttemptMode mode;
    private Integer remainingSeconds;
    private LocalDateTime startedAt;
    private List<StudentAnswerDto> answers;
    private List<ExamQuestionItemResponse> questions;
}
