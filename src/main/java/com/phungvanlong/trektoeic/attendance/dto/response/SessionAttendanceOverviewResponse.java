package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SessionAttendanceOverviewResponse {
    private Integer sessionNumber;
    private LocalDate sessionDate;
    private Integer totalStudents;
    private Integer markedStudentCount;
    private Integer presentCount;
    private Integer lateCount;
    private Integer absentCount;
    private Integer excusedCount;
    private Double attendanceRatePercent;
    private Boolean attendanceMarked;
}
