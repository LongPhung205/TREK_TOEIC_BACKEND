package com.phungvanlong.trektoeic.learning.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StartRemediationPlanDayRequest {
    @NotNull
    @Min(15)
    @Max(480)
    private Integer durationMinutes;
}
