package com.phungvanlong.trektoeic.attendance.dto.request;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAttendanceItemRequest {

    @NotNull(message = "{validation.not_null}")
    private Long studentId;

    @NotNull(message = "{validation.not_null}")
    private AttendanceStatus status;

    private String notes;
}

