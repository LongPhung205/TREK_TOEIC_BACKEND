package com.phungvanlong.trektoeic.attendance.dto.request;

import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAttendanceItemRequest {

    @NotNull(message = "Mã học viên không được để trống")
    private Long studentId;

    @NotNull(message = "Trạng thái điểm danh không được để trống")
    private AttendanceStatus status;

    private String notes;
}

