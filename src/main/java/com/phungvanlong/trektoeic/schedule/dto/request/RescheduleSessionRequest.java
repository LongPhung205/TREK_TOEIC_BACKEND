package com.phungvanlong.trektoeic.schedule.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RescheduleSessionRequest {
    @NotNull(message = "Ngày học mới không được để trống")
    private LocalDate newDate;

    @NotNull(message = "Giờ bắt đầu mới không được để trống")
    private LocalTime newStartTime;

    @NotNull(message = "Giờ kết thúc mới không được để trống")
    private LocalTime newEndTime;

    private Long newClassroomId;
    private Long newTeacherId;
    private String reason;
}
