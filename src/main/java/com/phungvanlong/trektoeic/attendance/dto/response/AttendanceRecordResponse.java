package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttendanceRecordResponse {

    private Long id;
    private Long classId;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private Integer sessionOrder;
    private LocalDate attendanceDate;
    private AttendanceStatus status;
    private String statusDescription;
    private String notes;
    private Long recordedById;
    private String recordedByName;
    private LocalDateTime createdAt;
}

