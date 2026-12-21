package com.phungvanlong.trektoeic.auth.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.auth.service.EmailService;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username:noreply@trektoeic.com}")
    private String fromEmail;

    @Value("${app.mail.from-name:TREK TOEIC Center}")
    private String fromName;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm - dd/MM/yyyy");
    private static final Locale DEFAULT_LOCALE = Locale.forLanguageTag("vi-VN");

    @Async
    @Override
    public void sendOtpEmail(String toEmail, String fullName, String otp) {
        sendOtpEmail(toEmail, fullName, otp, DEFAULT_LOCALE);
    }

    @Async
    @Override
    public void sendOtpEmail(String toEmail, String fullName, String otp, Locale locale) {
        Locale targetLocale = (locale != null) ? locale : DEFAULT_LOCALE;
        log.info("Sending OTP activation email to {} with locale {}", toEmail, targetLocale);
        try {
            Context context = new Context(targetLocale);
            context.setVariable("fullName", fullName);
            context.setVariable("otp", otp);

            String htmlContent = templateEngine.process("email/email-otp-activation", context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                message,
                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                StandardCharsets.UTF_8.name()
            );

            String subject = MessageUtils.getMessage("email.otp.subject", null, targetLocale);
            if (subject == null || subject.equals("email.otp.subject")) {
                subject = "[TREK TOEIC] Mã xác thực tài khoản của bạn";
            }

            helper.setFrom(fromEmail, fromName);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Successfully sent OTP email to {}", toEmail);
        } catch (Exception ex) {
            log.error("Failed to send OTP email to {}: {}", toEmail, ex.getMessage());
        }
    }

    @Async
    @Override
    public void sendGoogleAccountLinkOtp(String toEmail, String fullName, String otp, Locale locale) {
        Locale targetLocale = locale != null ? locale : DEFAULT_LOCALE;
        try {
            Context context = new Context(targetLocale);
            context.setVariable("fullName", fullName);
            context.setVariable("otp", otp);
            String html = templateEngine.process("email/google-account-link-otp", context);
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(fromEmail, fromName);
            helper.setTo(toEmail);
            String subject = MessageUtils.getMessage("email.google_link.subject", null, targetLocale);
            if (subject == null || subject.equals("email.google_link.subject")) {
                subject = targetLocale.getLanguage().equals("vi")
                    ? "[TREK TOEIC] Xác nhận liên kết tài khoản Google"
                    : "[TREK TOEIC] Confirm your Google account link";
            }
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (Exception ex) {
            log.error("Failed to send Google account link OTP to {}: {}", toEmail, ex.getMessage());
        }
    }

    @Async
    @Override
    public void sendResetPasswordEmail(String toEmail, String fullName, String resetLink) {
        sendResetPasswordEmail(toEmail, fullName, resetLink, DEFAULT_LOCALE);
    }

    @Async
    @Override
    public void sendResetPasswordEmail(String toEmail, String fullName, String resetLink, Locale locale) {
        Locale targetLocale = (locale != null) ? locale : DEFAULT_LOCALE;
        log.info("Sending reset password email to {} with locale {}", toEmail, targetLocale);
        try {
            Context context = new Context(targetLocale);
            context.setVariable("fullName", fullName);
            context.setVariable("resetLink", resetLink);
            context.setVariable("resetUrl", resetLink);

            String htmlContent = templateEngine.process("email/email-reset-password", context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                message,
                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                StandardCharsets.UTF_8.name()
            );

            String subject = MessageUtils.getMessage("email.reset.subject", null, targetLocale);
            if (subject == null || subject.equals("email.reset.subject")) {
                subject = "[TREK TOEIC] Hướng dẫn khôi phục mật khẩu";
            }

            helper.setFrom(fromEmail, fromName);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Successfully sent reset password email to {}", toEmail);
        } catch (Exception ex) {
            log.error("Failed to send reset password email to {}: {}", toEmail, ex.getMessage());
        }
    }

    @Async
    @Override
    public void sendPasswordChangedAlertEmail(String toEmail, String fullName, String changeTime, String ipAddress, String device) {
        sendPasswordChangedAlertEmail(toEmail, fullName, changeTime, ipAddress, device, DEFAULT_LOCALE);
    }

    @Async
    @Override
    public void sendPasswordChangedAlertEmail(String toEmail, String fullName, String changeTime, String ipAddress, String device, Locale locale) {
        Locale targetLocale = (locale != null) ? locale : DEFAULT_LOCALE;
        log.info("Sending password changed alert email to {} with locale {}", toEmail, targetLocale);
        try {
            Context context = new Context(targetLocale);
            context.setVariable("fullName", fullName);
            context.setVariable("changeTime", changeTime);
            context.setVariable("ipAddress", ipAddress);
            context.setVariable("device", device);

            String htmlContent = templateEngine.process("email/email-password-changed-alert", context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                message,
                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                StandardCharsets.UTF_8.name()
            );

            String subject = MessageUtils.getMessage("email.password_changed.subject", null, targetLocale);
            if (subject == null || subject.equals("email.password_changed.subject")) {
                subject = "[TREK TOEIC] Cảnh báo bảo mật: Mật khẩu của bạn vừa được thay đổi";
            }

            helper.setFrom(fromEmail, fromName);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Successfully sent password changed alert email to {}", toEmail);
        } catch (Exception ex) {
            log.error("Failed to send password changed alert email to {}: {}", toEmail, ex.getMessage());
        }
    }

    @Async
    @Override
    public void sendEnrollmentHoldEmail(
        String toEmail,
        String studentName,
        String enrollmentCode,
        String courseName,
        String className,
        String scheduleText,
        BigDecimal finalFee,
        LocalDateTime holdExpiresAt
    ) {
        sendEnrollmentHoldEmail(toEmail, studentName, enrollmentCode, courseName, className, scheduleText, finalFee, holdExpiresAt, DEFAULT_LOCALE);
    }

    @Async
    @Override
    public void sendEnrollmentHoldEmail(
        String toEmail,
        String studentName,
        String enrollmentCode,
        String courseName,
        String className,
        String scheduleText,
        BigDecimal finalFee,
        LocalDateTime holdExpiresAt,
        Locale locale
    ) {
        Locale targetLocale = (locale != null) ? locale : DEFAULT_LOCALE;
        log.info("Sending enrollment hold confirmation email for code {} to {} with locale {}", enrollmentCode, toEmail, targetLocale);
        try {
            Context context = new Context(targetLocale);
            context.setVariable("studentName", studentName);
            context.setVariable("enrollmentCode", enrollmentCode);
            context.setVariable("courseName", courseName);
            context.setVariable("className", className);
            context.setVariable("scheduleText", scheduleText);

            NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(targetLocale);
            String formattedFee = finalFee != null ? currencyFormat.format(finalFee) : "0 đ";
            context.setVariable("formattedFee", formattedFee);

            String formattedDeadline = holdExpiresAt != null ? holdExpiresAt.format(DATE_TIME_FORMATTER) : "";
            context.setVariable("formattedDeadline", formattedDeadline);

            String htmlContent = templateEngine.process("email/email-enrollment-hold-confirmation", context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                message,
                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                StandardCharsets.UTF_8.name()
            );

            helper.setFrom(fromEmail, fromName);
            helper.setTo(toEmail);
            String subject = MessageUtils.getMessage("email.enrollment_hold.subject", new Object[]{enrollmentCode}, targetLocale);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(message);
            log.info("Successfully sent enrollment hold email to {}", toEmail);
        } catch (Exception ex) {
            log.error("Failed to send enrollment hold email for code {}: {}", enrollmentCode, ex.getMessage());
        }
    }
}
