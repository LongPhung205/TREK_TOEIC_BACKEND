package com.phungvanlong.trektoeic.auth.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;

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
     * Send account registration OTP email with specific locale.
     */
    void sendOtpEmail(String toEmail, String fullName, String otp, Locale locale);

    void sendGoogleAccountLinkOtp(String toEmail, String fullName, String otp, Locale locale);

    /**
     * Send password reset email containing secure reset link.
     *
     * @param toEmail Recipient email address
     * @param fullName User full name
     * @param resetLink Full reset URL
     */
    void sendResetPasswordEmail(String toEmail, String fullName, String resetLink);

    /**
     * Send password reset email with specific locale.
     */
    void sendResetPasswordEmail(String toEmail, String fullName, String resetLink, Locale locale);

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
     * Send security warning email with specific locale.
     */
    void sendPasswordChangedAlertEmail(String toEmail, String fullName, String changeTime, String ipAddress, String device, Locale locale);

    /**
     * Send enrollment seat reservation confirmation email (24-hour hold).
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

    /**
     * Send enrollment seat reservation confirmation email with specific locale.
     */
    void sendEnrollmentHoldEmail(
            String toEmail,
            String studentName,
            String enrollmentCode,
            String courseName,
            String className,
            String scheduleText,
            BigDecimal finalFee,
            LocalDateTime holdExpiresAt,
            Locale locale
    );
}
