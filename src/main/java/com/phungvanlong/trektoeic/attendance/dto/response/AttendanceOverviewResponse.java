package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceOverviewResponse {
    private Long courseClassId;
    private Integer totalStudents;
    private Integer totalSessions;
    private Integer markedSessionCount;
    private Integer totalPresentCount;
    private Integer totalLateCount;
    private Integer totalAbsentCount;
    private Integer totalExcusedCount;
    private Double averageAttendanceRatePercent;
    private List<SessionAttendanceOverviewResponse> sessions;
}
