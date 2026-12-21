package com.phungvanlong.trektoeic.schedule.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreviewScheduleRequest {

    @NotNull(message = "{validation.not_null}")
    private Long courseId;

    @NotNull(message = "{validation.not_null}")
    private LocalDate startDate;

    @NotEmpty(message = "{validation.not_null}")
    private List<ClassScheduleItemRequest> schedules;
}
