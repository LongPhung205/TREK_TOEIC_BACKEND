package com.phungvanlong.trektoeic.schedule.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RescheduleSessionRequest {
    @NotNull(message = "{validation.not_null}")
    private LocalDate newDate;

    @NotNull(message = "{validation.not_null}")
    private LocalTime newStartTime;

    @NotNull(message = "{validation.not_null}")
    private LocalTime newEndTime;

    private Long newClassroomId;
    private Long newTeacherId;
    private String reason;
}
