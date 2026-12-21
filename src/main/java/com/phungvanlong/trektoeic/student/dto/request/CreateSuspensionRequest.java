package com.phungvanlong.trektoeic.student.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSuspensionRequest {
    @NotNull(message = "{validation.not_null}")
    private Long studentAccountId;

    @NotNull(message = "{validation.not_null}")
    private Long classId;

    @NotNull(message = "{validation.not_null}")
    private String reason;

    @Min(value = 1, message = "{validation.min_value}")
    @Max(value = 6, message = "{validation.max_value}")
    @Builder.Default
    private Integer months = 6;
}
