package com.phungvanlong.trektoeic.auth.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service for sending asynchronous transactional emails with Thymeleaf HTML templates.
 */
public interface EmailService {

    /**
     * Send account registration OTP email.
     *
     * @param toEmail Recipient email address
     * @param fullName User full name
     * @param otp 6-digit OTP code
     */
    void sendOtpEmail(String toEmail, String fullName, String otp);

    /**
     * Send password reset email containing secure reset link.
     *
     * @param toEmail Recipient email address
     * @param fullName User full name
     * @param resetLink Full reset URL
     */
    void sendResetPasswordEmail(String toEmail, String fullName, String resetLink);

    /**
     * Send security warning email after password change.
     *
     * @param toEmail Recipient email address
     * @param fullName User full name
     * @param changeTime Formatted time of change
     * @param ipAddress IP address of client
     * @param device Device/browser info
     */
    void sendPasswordChangedAlertEmail(String toEmail, String fullName, String changeTime, String ipAddress, String device);

    /**
     * Send enrollment seat reservation confirmation email (24-hour hold).
     *
     * @param toEmail Recipient email address
     * @param studentName Student full name
     * @param enrollmentCode Unique enrollment code (e.g. DK202411001)
     * @param courseName Name of course
     * @param className Name of class
     * @param scheduleText Class schedule description
     * @param finalFee Amount to be paid
     * @param holdExpiresAt Expiration deadline of reservation
     */
    void sendEnrollmentHoldEmail(
            String toEmail,
            String studentName,
            String enrollmentCode,
            String courseName,
            String className,
            String scheduleText,
            BigDecimal finalFee,
            LocalDateTime holdExpiresAt
    );
}
