package com.phungvanlong.trektoeic.attendance.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordAttendanceRequest {

    private Long sessionId;

    @NotNull(message = "Số thứ tự buổi học không được để trống")
    private Integer sessionOrder;

    @NotNull(message = "Ngày điểm danh không được để trống")
    private LocalDate attendanceDate;

    @NotEmpty(message = "Danh sách học viên điểm danh không được để trống")
    @Valid
    private List<StudentAttendanceItemRequest> records;
}

