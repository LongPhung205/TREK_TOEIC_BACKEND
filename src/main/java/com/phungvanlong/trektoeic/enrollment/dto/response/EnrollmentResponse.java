package com.phungvanlong.trektoeic.enrollment.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Detailed response DTO for course enrollment reservation (DK04).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollmentResponse {

    private Long id;
    private String enrollmentCode;
    private Long courseId;
    private String courseName;
    private Long classId;
    private String classCode;
    private String className;
    private LearningFormat learningFormat;
    private String scheduleText;
    private String roomOrLink;
    private LocalDate startDate;
    private String studentName;
    private String studentPhone;
    private String studentEmail;
    private BigDecimal originalFee;
    private BigDecimal discountAmount;
    private BigDecimal finalFee;
    private String voucherCode;
    private EnrollmentStatus status;
    private LocalDateTime holdExpiresAt;
    private String note;
    private LocalDateTime createdAt;
}

