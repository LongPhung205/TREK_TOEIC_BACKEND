package com.phungvanlong.trektoeic.schedule.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

/**
 * Weekly recurring schedule template item.
 * dayOfWeek: 2 (Monday) .. 8 (Sunday).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClassScheduleItemRequest {

    @NotNull(message = "{validation.not_null}")
    @Min(value = 2, message = "{validation.day_of_week_min}")
    @Max(value = 8, message = "{validation.day_of_week_max}")
    private Integer dayOfWeek;

    @NotNull(message = "{validation.not_null}")
    private LocalTime startTime;

    @NotNull(message = "{validation.not_null}")
    private LocalTime endTime;

    private Long defaultClassroomId;
}
