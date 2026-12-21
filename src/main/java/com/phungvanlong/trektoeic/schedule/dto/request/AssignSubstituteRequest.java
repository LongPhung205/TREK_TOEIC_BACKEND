package com.phungvanlong.trektoeic.schedule.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignSubstituteRequest {
    @NotNull(message = "{validation.not_null}")
    private Long substituteTeacherId;
    private String reason;
}
