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
public class AttendanceAuditEntryResponse {
    private Long id;
    private Long attendanceId;
    private Long studentId;
    private String studentName;
    private Long actorId;
    private String actorName;
    private String actorEmail;
    private Integer sessionNumber;
    private String action;
    private String previousStatus;
    private String newStatus;
    private String previousNote;
    private String newNote;
    private LocalDateTime changedAt;
}
