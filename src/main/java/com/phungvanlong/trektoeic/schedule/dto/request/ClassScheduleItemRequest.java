package com.phungvanlong.trektoeic.schedule.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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

    @NotNull(message = "Thứ trong tuần không được để trống")
    @Min(value = 2, message = "Thứ trong tuần tối thiểu là 2 (Thứ Hai)")
    @Max(value = 8, message = "Thứ trong tuần tối đa là 8 (Chủ Nhật)")
    private Integer dayOfWeek;

    @NotNull(message = "Giờ bắt đầu không được để trống")
    private LocalTime startTime;

    @NotNull(message = "Giờ kết thúc không được để trống")
    private LocalTime endTime;

    private Long defaultClassroomId;
}
