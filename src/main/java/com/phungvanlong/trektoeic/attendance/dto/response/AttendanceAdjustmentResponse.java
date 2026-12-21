package com.phungvanlong.trektoeic.attendance.dto.response;

import lombok.*;
import com.phungvanlong.trektoeic.attendance.enums.AdjustmentType;
import com.phungvanlong.trektoeic.attendance.enums.ApprovalStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceAdjustmentResponse {

    private Long id;
    private Long attendanceId;
    private Long shiftId;
    private String shiftCode;
    private Long teacherId;
    private String teacherName;
    private AdjustmentType adjustmentType;
    private LocalDateTime requestedCheckIn;
    private LocalDateTime requestedCheckOut;
    private String reason;
    private String proofImageUrl;
    private ApprovalStatus approvalStatus;
    private String adminResponseNote;
    private String reviewedByName;
    private LocalDateTime reviewedAt;
    private LocalDateTime createdAt;
}
