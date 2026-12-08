package com.phungvanlong.trektoeic.live.dto.request;

import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CreateLiveExamSessionRequest {
    @NotNull
    private Long testId;

    @NotNull
    private AttemptMode mode;

    private List<Integer> parts;
}
