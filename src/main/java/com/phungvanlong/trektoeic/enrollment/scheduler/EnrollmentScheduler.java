package com.phungvanlong.trektoeic.enrollment.scheduler;

import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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

        for (CourseEnrollment enrollment : expiredList) {
            enrollment.setStatus(EnrollmentStatus.EXPIRED);

            // Reclaim seat in CourseClass
            CourseClass courseClass = enrollment.getCourseClass();
            if (courseClass != null) {
                int currentStudents = courseClass.getCurrentStudents();
                if (currentStudents > 0) {
                    courseClass.setCurrentStudents(currentStudents - 1);
                }
                if (courseClass.getStatus() == ClassStatus.FULL) {
                    courseClass.setStatus(ClassStatus.OPEN);
                }
                courseClassRepository.save(courseClass);
                log.info("Revoked seat in class {} (new current: {}/{}) for expired enrollment {}",
                        courseClass.getClassCode(), courseClass.getCurrentStudents(), courseClass.getMaxStudents(),
                        enrollment.getEnrollmentCode());
            }

            // Refund promotion voucher used count if applied
            PromotionVoucher voucher = enrollment.getVoucher();
            if (voucher != null) {
                int usedCount = voucher.getUsedCount();
                if (usedCount > 0) {
                    voucher.setUsedCount(usedCount - 1);
                }
                promotionVoucherRepository.save(voucher);
                log.info("Refunded voucher usage for code {} (new usedCount: {}) for expired enrollment {}",
                        voucher.getVoucherCode(), voucher.getUsedCount(), enrollment.getEnrollmentCode());
            }

            enrollmentRepository.save(enrollment);
        }

        log.info("Finished revoking {} expired enrollments successfully.", expiredList.size());
    }
}

