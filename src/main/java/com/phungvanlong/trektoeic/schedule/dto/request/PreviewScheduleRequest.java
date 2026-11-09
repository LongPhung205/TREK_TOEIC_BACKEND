package com.phungvanlong.trektoeic.schedule.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreviewScheduleRequest {

    @NotNull(message = "Khóa học không được để trống")
    private Long courseId;

    @NotNull(message = "Ngày khai giảng không được để trống")
    private LocalDate startDate;

    @NotEmpty(message = "Lịch học tuần không được để trống")
    private List<ClassScheduleItemRequest> schedules;
}
