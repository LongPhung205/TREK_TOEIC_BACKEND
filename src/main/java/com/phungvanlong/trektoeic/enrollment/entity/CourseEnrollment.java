package com.phungvanlong.trektoeic.enrollment.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.common.entity.BaseAuditEntity;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Course enrollment booking and seat reservation record.
 */
@Entity
@Table(name = "course_enrollment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseEnrollment extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "enrollment_code", nullable = false, unique = true, length = 50)
    private String enrollmentCode;

    @Column(name = "account_id")
    private Long accountId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id", nullable = false)
    private CourseClass courseClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "voucher_id")
    private PromotionVoucher voucher;

    @Column(name = "student_name", nullable = false, length = 100)
    private String studentName;

    @Column(name = "student_phone", nullable = false, length = 10)
    private String studentPhone;

    @Column(name = "student_email", nullable = false, length = 150)
    private String studentEmail;

    @Column(name = "original_fee", nullable = false, precision = 15, scale = 2)
    private BigDecimal originalFee;

    @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2)
    @Builder.Default
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "final_fee", nullable = false, precision = 15, scale = 2)
    private BigDecimal finalFee;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private EnrollmentStatus status = EnrollmentStatus.PENDING_PAYMENT;

    @Column(name = "hold_expires_at", nullable = false)
    private LocalDateTime holdExpiresAt;

    @Column(name = "entry_test_score")
    private Integer entryTestScore;

    @Column(name = "target_score", nullable = false)
    @Builder.Default
    private Integer targetScore = 650;

    @Column(name = "attendance_rate", nullable = false)
    @Builder.Default
    private Double attendanceRate = 0.0;

    @Column(name = "homework_completion_rate", nullable = false)
    @Builder.Default
    private Double homeworkCompletionRate = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(name = "academic_status", nullable = false, length = 30)
    @Builder.Default
    private AcademicStatus academicStatus = AcademicStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_warning_level", nullable = false, length = 30)
    @Builder.Default
    private RiskWarningLevel riskWarningLevel = RiskWarningLevel.NORMAL;

    @Column(name = "risk_notes", columnDefinition = "TEXT")
    private String riskNotes;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;
}

