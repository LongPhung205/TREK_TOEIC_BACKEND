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
public class AttendanceSessionDataResponse {

    private Long courseClassId;
    private Integer sessionNumber;
    private Integer totalStudents;
    private Integer presentCount;
    private Integer absentCount;
    private Integer excusedCount;
    private Integer lateCount;
    private List<ClassAttendanceItemResponse> attendances;
}
