package com.phungvanlong.trektoeic.learning.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateRemediationPlanRequest {

    @NotNull
    @Min(1)
    private Long baselineAttemptId;

    @NotNull
    @Min(1)
    @Max(90)
    private Integer targetDays;
}
