package com.phungvanlong.trektoeic.auth.service;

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
}

