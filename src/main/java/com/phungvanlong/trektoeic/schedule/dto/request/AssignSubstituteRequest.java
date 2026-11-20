package com.phungvanlong.trektoeic.schedule.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignSubstituteRequest {
    @NotNull(message = "{validation.not_null}")
    private Long substituteTeacherId;
    private String reason;
}
