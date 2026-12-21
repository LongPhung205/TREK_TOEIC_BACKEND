package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.Builder;
import lombok.Data;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class LiveExamSessionResponse {
    private Long id;
    private Long roomId;
    private Long testId;
    private String testTitle;
    private AttemptMode mode;
    private List<Integer> parts;
    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;
    private String status;
    private Long myAttemptId;
    private String myAttemptStatus;
}
