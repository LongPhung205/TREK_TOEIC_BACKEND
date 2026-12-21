package com.phungvanlong.trektoeic.live.dto.request;

import lombok.*;
import lombok.Data;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Data
public class CreateLiveExamSessionRequest {
    @NotNull
    private Long testId;

    @NotNull
    private AttemptMode mode;

    private List<Integer> parts;
}
