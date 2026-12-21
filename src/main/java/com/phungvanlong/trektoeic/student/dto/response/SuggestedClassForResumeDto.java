package com.phungvanlong.trektoeic.student.dto.response;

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
public class SuggestedClassForResumeDto {
    private Long classId;
    private String classCode;
    private String className;
    private Integer currentStudents;
    private Integer maxStudents;
    private Integer completedSessions;
    private Integer totalSessions;
    private LocalDate startDate;
    private LocalDate endDate;
    private String scheduleText;
    private Integer matchDelta; // Difference between student progress and class progress
}
