package com.phungvanlong.trektoeic.enrollment.event;

import lombok.*;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Domain event published when a course enrollment seat reservation is created.
 */
@Getter
public class EnrollmentCreatedEvent extends ApplicationEvent {

    private final String toEmail;
    private final String studentName;
    private final String enrollmentCode;
    private final String courseName;
    private final String className;
    private final String scheduleText;
    private final BigDecimal finalFee;
    private final LocalDateTime holdExpiresAt;
    private final Locale locale;

    public EnrollmentCreatedEvent(
            Object source,
            String toEmail,
            String studentName,
            String enrollmentCode,
            String courseName,
            String className,
            String scheduleText,
            BigDecimal finalFee,
            LocalDateTime holdExpiresAt
    ) {
        this(source, toEmail, studentName, enrollmentCode, courseName, className, scheduleText, finalFee, holdExpiresAt, Locale.forLanguageTag("vi"));
    }

    public EnrollmentCreatedEvent(
            Object source,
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
        super(source);
        this.toEmail = toEmail;
        this.studentName = studentName;
        this.enrollmentCode = enrollmentCode;
        this.courseName = courseName;
        this.className = className;
        this.scheduleText = scheduleText;
        this.finalFee = finalFee;
        this.holdExpiresAt = holdExpiresAt;
        this.locale = locale != null ? locale : Locale.forLanguageTag("vi");
    }
}

