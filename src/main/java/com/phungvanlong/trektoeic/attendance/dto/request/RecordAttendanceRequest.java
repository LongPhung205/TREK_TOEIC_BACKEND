package com.phungvanlong.trektoeic.attendance.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecordAttendanceRequest {

    private Long sessionId;

    @NotNull(message = "{validation.not_null}")
    private Integer sessionOrder;

    @NotNull(message = "{validation.not_null}")
    private LocalDate attendanceDate;

    @NotEmpty(message = "{validation.not_null}")
    @Valid
    private List<StudentAttendanceItemRequest> records;
}

