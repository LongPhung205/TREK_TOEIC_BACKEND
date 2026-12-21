package com.phungvanlong.trektoeic.account.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.dto.response.AdminClassCapacityResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminDashboardStatsResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminRecentEnrollmentResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminTargetScoreStatResponse;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.service.AdminDashboardService;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Service implementation for Admin Central Dashboard analytics.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final AccountRepository accountRepository;
    private final CourseRepository courseRepository;
    private final CourseClassRepository courseClassRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final PromotionVoucherRepository promotionVoucherRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;

    @Override
    public AdminDashboardStatsResponse getDashboardStats() {
        long totalAccounts = accountRepository.countByIsDeletedFalse();
        long totalStudents = accountRepository.countByRoleRoleCodeAndIsDeletedFalse(RoleType.STUDENT);
        long totalTeachers = accountRepository.countByRoleRoleCodeAndIsDeletedFalse(RoleType.TEACHER);
        long totalCourses = courseRepository.countByIsDeletedFalse();
        long activeClasses = courseClassRepository.countByStatusAndIsDeletedFalse(ClassStatus.OPEN);
        long totalClasses = courseClassRepository.countByIsDeletedFalse();

        long pendingEnrollments = enrollmentRepository.countByStatusAndIsDeletedFalse(EnrollmentStatus.PENDING_PAYMENT);
        long paidEnrollments = enrollmentRepository.countByStatusAndIsDeletedFalse(EnrollmentStatus.PAID);
        long expiredEnrollments = enrollmentRepository.countByStatusAndIsDeletedFalse(EnrollmentStatus.EXPIRED);

        BigDecimal paidEnrollmentValue = enrollmentRepository.sumFinalFeeByStatus(EnrollmentStatus.PAID);
        BigDecimal totalRevenue = paymentTransactionRepository.sumSuccessfulPaymentAmount();
        long reconciledPaymentCount = paymentTransactionRepository.countByStatus(PaymentStatus.SUCCESS);
        Long vouchersUsed = promotionVoucherRepository.sumUsedCount();

        List<CourseClass> classes = courseClassRepository.findByIsDeletedFalseOrderByStartDateAsc();
        int totalMaxSeats = 0;
        int totalCurrentSeats = 0;
        for (CourseClass c : classes) {
            totalMaxSeats += (c.getMaxStudents() != null ? c.getMaxStudents() : 0);
            totalCurrentSeats += (c.getCurrentStudents() != null ? c.getCurrentStudents() : 0);
        }
        double classOccupancyRate = totalMaxSeats > 0
                ? BigDecimal.valueOf(((double) totalCurrentSeats / totalMaxSeats) * 100.0)
                        .setScale(1, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        long nearlyFullClasses = classes.stream()
                .filter(c -> {
                    int max = c.getMaxStudents() != null ? c.getMaxStudents() : 0;
                    int current = c.getCurrentStudents() != null ? c.getCurrentStudents() : 0;
                    int remaining = max - current;
                    return remaining > 0 && remaining <= 5;
                })
                .count();

        // Calculate Target Score Distribution from actual course classes in database
        Map<Integer, Long> scoreStudentMap = new TreeMap<>();
        long totalEnrolledInClasses = 0;
        for (CourseClass c : classes) {
            if (c.getCourse() != null && c.getCourse().getTargetScore() != null) {
                int score = c.getCourse().getTargetScore();
                int current = c.getCurrentStudents() != null ? c.getCurrentStudents() : 0;
                scoreStudentMap.put(score, scoreStudentMap.getOrDefault(score, 0L) + current);
                totalEnrolledInClasses += current;
            }
        }

        final long finalEnrolledTotal = totalEnrolledInClasses;
        List<AdminTargetScoreStatResponse> targetScoreStats = scoreStudentMap.entrySet().stream()
                .map(entry -> {
                    int score = entry.getKey();
                    long count = entry.getValue();
                    double pct = finalEnrolledTotal > 0
                            ? BigDecimal.valueOf((count * 100.0) / finalEnrolledTotal).setScale(1, RoundingMode.HALF_UP).doubleValue()
                            : 0.0;
                    String label = formatTargetScoreLabel(score);
                    return AdminTargetScoreStatResponse.builder()
                            .targetScore(score)
                            .label(label)
                            .studentCount(count)
                            .percentage(pct)
                            .build();
                })
                .sorted((a, b) -> Integer.compare(b.getTargetScore(), a.getTargetScore()))
                .toList();

        return AdminDashboardStatsResponse.builder()
                .totalAccounts(totalAccounts)
                .totalStudents(totalStudents)
                .totalTeachers(totalTeachers)
                .totalCourses(totalCourses)
                .activeClasses(activeClasses)
                .totalClasses(totalClasses)
                .pendingEnrollments(pendingEnrollments)
                .paidEnrollments(paidEnrollments)
                .expiredEnrollments(expiredEnrollments)
                .totalRevenue(totalRevenue != null ? totalRevenue : BigDecimal.ZERO)
                .paidEnrollmentValue(paidEnrollmentValue != null ? paidEnrollmentValue : BigDecimal.ZERO)
                .reconciledPaymentCount(reconciledPaymentCount)
                .totalVouchersUsed(vouchersUsed != null ? vouchersUsed : 0L)
                .classOccupancyRate(classOccupancyRate)
                .nearlyFullClassesCount(nearlyFullClasses)
                .targetScoreStats(targetScoreStats)
                .build();
    }

    private String formatTargetScoreLabel(int targetScore) {
        if (targetScore >= 800) {
            return "Mục tiêu TOEIC " + targetScore + "+ (Master / Cao Cấp)";
        } else if (targetScore >= 650) {
            return "Mục tiêu TOEIC " + targetScore + "+ (Chuyên Sâu / Bứt Phá)";
        } else if (targetScore >= 600) {
            return "Mục tiêu TOEIC " + targetScore + "+ (Luyện Thi Cấp Tốc)";
        } else {
            return "Mục tiêu TOEIC " + targetScore + "+ (Nền Tảng Căn Bản)";
        }
    }

    @Override
    public List<AdminRecentEnrollmentResponse> getRecentEnrollments() {
        List<CourseEnrollment> list = enrollmentRepository.findTop10ByIsDeletedFalseOrderByCreatedAtDesc();
        return list.stream().map(e -> AdminRecentEnrollmentResponse.builder()
                .id(e.getId())
                .enrollmentCode(e.getEnrollmentCode())
                .studentName(e.getStudentName())
                .studentPhone(e.getStudentPhone())
                .studentEmail(e.getStudentEmail())
                .courseName(e.getCourseClass() != null && e.getCourseClass().getCourse() != null
                        ? e.getCourseClass().getCourse().getCourseName() : null)
                .classCode(e.getCourseClass() != null ? e.getCourseClass().getClassCode() : null)
                .className(e.getCourseClass() != null ? e.getCourseClass().getClassName() : null)
                .finalFee(e.getFinalFee())
                .status(e.getStatus())
                .holdExpiresAt(e.getHoldExpiresAt())
                .createdAt(e.getCreatedAt())
                .build()
        ).toList();
    }

    @Override
    public List<AdminClassCapacityResponse> getClassCapacities() {
        List<CourseClass> classes = courseClassRepository.findByIsDeletedFalseOrderByStartDateAsc();
        return classes.stream().map(c -> {
            int max = c.getMaxStudents() != null ? c.getMaxStudents() : 0;
            int current = c.getCurrentStudents() != null ? c.getCurrentStudents() : 0;
            int remaining = Math.max(0, max - current);
            double rate = max > 0
                    ? BigDecimal.valueOf(((double) current / max) * 100.0).setScale(1, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;

            String teacherName = null;
            if (c.getTeacher() != null && c.getTeacher().getUserProfile() != null) {
                teacherName = c.getTeacher().getUserProfile().getFullName();
            }

            return AdminClassCapacityResponse.builder()
                    .id(c.getId())
                    .classCode(c.getClassCode())
                    .className(c.getClassName())
                    .classNameEn(c.getClassNameEn())
                    .courseName(c.getCourse() != null ? c.getCourse().getCourseName() : null)
                    .courseNameEn(c.getCourse() != null ? c.getCourse().getCourseNameEn() : null)
                    .courseBannerUrl(c.getCourse() != null ? c.getCourse().getBannerUrl() : null)
                    .teacherId(c.getTeacherId())
                    .teacherName(teacherName)
                    .learningFormat(c.getLearningFormat())
                    .scheduleText(c.getScheduleText())
                    .roomOrLink(c.getRoomOrLink())
                    .startDate(c.getStartDate())
                    .endDate(c.getEndDate())
                    .maxStudents(max)
                    .currentStudents(current)
                    .remainingSeats(remaining)
                    .status(c.getStatus())
                    .occupancyRate(rate)
                    .build();
        }).toList();
    }
}

