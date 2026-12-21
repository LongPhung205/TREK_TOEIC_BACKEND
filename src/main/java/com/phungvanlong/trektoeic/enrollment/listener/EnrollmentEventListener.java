package com.phungvanlong.trektoeic.enrollment.listener;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.auth.service.EmailService;
import com.phungvanlong.trektoeic.enrollment.event.EnrollmentCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Event listener that handles enrollment creation domain events asynchronously
 * after the database transaction has successfully committed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EnrollmentEventListener {

    private final EmailService emailService;

    /**
     * Handle seat reservation confirmation email sending.
     * Executed asynchronously after transaction commit to ensure database consistency
     * and prevent SMTP latency or failures from impacting user registration flow.
     *
     * @param event The enrollment created domain event
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleEnrollmentCreatedEvent(EnrollmentCreatedEvent event) {
        log.info("Processing EnrollmentCreatedEvent for code: {} to email: {}",
                event.getEnrollmentCode(), event.getToEmail());
        try {
            emailService.sendEnrollmentHoldEmail(
                    event.getToEmail(),
                    event.getStudentName(),
                    event.getEnrollmentCode(),
                    event.getCourseName(),
                    event.getClassName(),
                    event.getScheduleText(),
                    event.getFinalFee(),
                    event.getHoldExpiresAt(),
                    event.getLocale()
            );
            log.info("Successfully sent hold confirmation email for enrollment code: {}", event.getEnrollmentCode());
        } catch (Exception ex) {
            log.warn("Failed to send enrollment hold confirmation email for code: {}. Cause: {}",
                    event.getEnrollmentCode(), ex.getMessage());
            // Do not rethrow - transaction is already committed, email failure should not crash system
        }
    }
}

