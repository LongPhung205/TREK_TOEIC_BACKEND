package com.phungvanlong.trektoeic.course.service;

import org.springframework.stereotype.Component;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Defines the registration cutoff and maximum duration of a seat hold. */
@Component
public class ClassRegistrationWindow {

    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private final Clock clock;

    public ClassRegistrationWindow(Clock clock) {
        this.clock = clock.withZone(VIETNAM_ZONE);
    }

    public LocalDateTime registrationCutoff(LocalDate startDate) {
        return startDate.minusDays(1).atStartOfDay();
    }

    public boolean isClosed(LocalDate startDate) {
        return !LocalDateTime.now(clock).isBefore(registrationCutoff(startDate));
    }

    public LocalDateTime currentTime() {
        return LocalDateTime.now(clock);
    }

    public LocalDateTime holdExpiresAt(LocalDate startDate, LocalDateTime createdAt) {
        LocalDateTime maximumHoldExpiry = createdAt.plusHours(24);
        if (startDate == null) {
            return maximumHoldExpiry;
        }
        LocalDateTime cutoff = registrationCutoff(startDate);
        return maximumHoldExpiry.isBefore(cutoff) ? maximumHoldExpiry : cutoff;
    }

    public ClassStatus statusAfterSeatRelease(ClassStatus currentStatus, LocalDate startDate) {
        if (currentStatus != ClassStatus.FULL) {
            return currentStatus;
        }
        return startDate != null && isClosed(startDate)
                ? ClassStatus.REGISTRATION_CLOSED
                : ClassStatus.OPEN;
    }
}
