package com.phungvanlong.trektoeic.exam.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartPracticeRequest {

    @NotNull(message = "{validation.not_null}")
    private Long testId;

    @NotEmpty(message = "{validation.not_null}")
    private List<Long> questionIds;
}
