package com.phungvanlong.trektoeic.enrollment.scheduler;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.ClassRegistrationWindow;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

/**
 * Scheduled job to periodically revoke expired 24-hour seat reservations,
 * returning occupied seats to classes and refunding used count to promotion vouchers.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnrollmentScheduler {

    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseClassRepository courseClassRepository;
    private final PromotionVoucherRepository promotionVoucherRepository;
    private final ClassRegistrationWindow registrationWindow;

    @Scheduled(fixedRate = 300000)
    @Transactional
    public void closeRegistrationAtCutoff() {
        LocalDate today = registrationWindow.currentTime().toLocalDate();
        int closed = courseClassRepository.closeRegistrationForUpcomingClasses(
                today,
                today.plusDays(1),
                List.of(ClassStatus.OPEN, ClassStatus.FULL),
                ClassStatus.REGISTRATION_CLOSED);
        if (closed > 0) {
            log.info("Closed registration for {} classes reaching their cutoff.", closed);
        }
    }

    /**
     * Run every 5 minutes (300,000 ms) to sweep pending enrollments past their hold expiration.
     */
    @Scheduled(fixedRate = 300000)
    @Transactional
    public void sweepExpiredEnrollments() {
        LocalDateTime now = LocalDateTime.now();
        List<CourseEnrollment> expiredList = enrollmentRepository
                .findByStatusAndHoldExpiresAtBeforeAndIsDeletedFalse(EnrollmentStatus.PENDING_PAYMENT, now);

        if (expiredList.isEmpty()) {
            return;
        }

        log.info("Found {} expired enrollments to revoke.", expiredList.size());

        for (CourseEnrollment candidate : expiredList) {
            revokeSingleEnrollment(candidate);
        }

        log.info("Finished revoking {} expired enrollments successfully.", expiredList.size());
    }

    private void revokeSingleEnrollment(CourseEnrollment candidate) {
        // Acquire pessimistic write lock before evaluating expiration
        CourseEnrollment enrollment = enrollmentRepository.findByIdWithLock(candidate.getId())
                .orElse(candidate);

        // If already marked PAID concurrently by a webhook, do not revoke!
        if (enrollment.getStatus() == EnrollmentStatus.PAID) {
            log.info("Enrollment {} was already paid concurrently. Skipping expiration sweep.", enrollment.getEnrollmentCode());
            return;
        }

        enrollment.setStatus(EnrollmentStatus.EXPIRED);

        reclaimSeat(enrollment.getCourseClass(), enrollment.getEnrollmentCode());
        refundVoucherUsage(enrollment.getVoucher(), enrollment.getEnrollmentCode());

        enrollmentRepository.save(enrollment);
    }

    private void reclaimSeat(CourseClass courseClass, String enrollmentCode) {
        if (courseClass == null) {
            return;
        }
        CourseClass lockedClass = courseClassRepository.findByIdWithLock(courseClass.getId())
                .orElse(courseClass);
        int currentStudents = lockedClass.getCurrentStudents();
        if (currentStudents > 0) {
            lockedClass.setCurrentStudents(currentStudents - 1);
        }
        lockedClass.setStatus(registrationWindow.statusAfterSeatRelease(
                lockedClass.getStatus(), lockedClass.getStartDate()));
        courseClassRepository.save(lockedClass);
        log.info("Revoked seat in class {} (new current: {}/{}) for expired enrollment {}",
                lockedClass.getClassCode(), lockedClass.getCurrentStudents(), lockedClass.getMaxStudents(),
                enrollmentCode);
    }

    private void refundVoucherUsage(PromotionVoucher voucher, String enrollmentCode) {
        if (voucher == null) {
            return;
        }
        int usedCount = voucher.getUsedCount();
        if (usedCount > 0) {
            voucher.setUsedCount(usedCount - 1);
        }
        promotionVoucherRepository.save(voucher);
        log.info("Refunded voucher usage for code {} (new usedCount: {}) for expired enrollment {}",
                voucher.getVoucherCode(), voucher.getUsedCount(), enrollmentCode);
    }
}

