package com.phungvanlong.trektoeic.student.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.student.enums.SuspensionStatus;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentSuspensionResponse {
    private Long id;
    private Long studentAccountId;
    private String studentName;
    private String studentEmail;
    private Long classId;
    private String classCode;
    private String className;
    private String courseName;
    private Integer completedSessionsCount;
    private Integer totalSessions;
    private LocalDate suspendedAt;
    private LocalDate expiredDate;
    private SuspensionStatus status;
    private String reason;
    private Long resumedClassId;
    private String resumedClassCode;
    private String resumedClassName;
}
