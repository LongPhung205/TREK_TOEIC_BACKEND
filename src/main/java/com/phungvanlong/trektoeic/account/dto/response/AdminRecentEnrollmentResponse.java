package com.phungvanlong.trektoeic.account.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Lightweight recent enrollment item for Admin Dashboard live feeds.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminRecentEnrollmentResponse {

    private Long id;
    private String enrollmentCode;
    private String studentName;
    private String studentPhone;
    private String studentEmail;
    private String courseName;
    private String classCode;
    private String className;
    private BigDecimal finalFee;
    private EnrollmentStatus status;
    private LocalDateTime holdExpiresAt;
    private LocalDateTime createdAt;
}

