package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AtRiskStudentResponse {

    private Long enrollmentId;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String studentPhone;
    private Long courseClassId;
    private String classCode;
    private String className;
    private Double attendanceRatePercent;
    private Integer consecutiveAbsences;
    private Integer totalAbsences;
    private String academicStatus;
    private String riskLevel;
    private Boolean isLocked;
    private LocalDateTime lockedAt;
    private String lockReason;
    private LocalDateTime lastWarningSentAt;
}
