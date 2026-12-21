package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassRosterResponse {

    private Long classId;
    private String classCode;
    private String className;
    private String courseName;
    private Integer totalSessions;
    private Long completedSessions;
    private Integer totalStudents;
    private Double averageAttendanceRate;
    private Long atRiskCount;
    private List<StudentRosterItemResponse> students;
}

