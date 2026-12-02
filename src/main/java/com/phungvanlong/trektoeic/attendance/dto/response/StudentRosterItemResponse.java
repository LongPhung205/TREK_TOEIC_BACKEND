package com.phungvanlong.trektoeic.attendance.dto.response;

import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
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
public class StudentRosterItemResponse {

    private Long enrollmentId;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String studentPhone;
    private Integer entryTestScore;
    private Integer targetScore;
    private Double attendanceRate;
    private Double homeworkCompletionRate;
    private AcademicStatus academicStatus;
    private String academicStatusDescription;
    private RiskWarningLevel riskWarningLevel;
    private String riskWarningDescription;
    private String riskNotes;
    private Long attendedSessionsCount;
    private Long absentSessionsCount;
    private Boolean isAtRisk;
}

