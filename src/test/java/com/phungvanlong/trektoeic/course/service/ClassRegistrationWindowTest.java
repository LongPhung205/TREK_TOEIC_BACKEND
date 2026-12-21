package com.phungvanlong.trektoeic.course.service;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassRegistrationWindowTest {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate START_DATE = LocalDate.of(2027, 1, 10);

    @Test
    void cutoffIsMidnightVietnamTimeOnPreviousCalendarDay() {
        var policy = new ClassRegistrationWindow(Clock.fixed(
                Instant.parse("2027-01-08T17:00:00Z"), VIETNAM));

        assertEquals(LocalDateTime.of(2027, 1, 9, 0, 0), policy.registrationCutoff(START_DATE));
    }

    @Test
    void isClosedAtCutoff() {
        var before = new ClassRegistrationWindow(Clock.fixed(
                Instant.parse("2027-01-08T16:59:59Z"), VIETNAM));
        var atCutoff = new ClassRegistrationWindow(Clock.fixed(
                Instant.parse("2027-01-08T17:00:00Z"), VIETNAM));
        var after = new ClassRegistrationWindow(Clock.fixed(
                Instant.parse("2027-01-08T17:00:01Z"), VIETNAM));

        assertFalse(before.isClosed(START_DATE));
        assertTrue(atCutoff.isClosed(START_DATE));
        assertTrue(after.isClosed(START_DATE));
    }

    @Test
    void holdExpiryUsesEarlierOfTwentyFourHoursOrCutoff() {
        var policy = new ClassRegistrationWindow(Clock.system(VIETNAM));
        var createdBeforeCutoff = LocalDateTime.of(2027, 1, 8, 12, 0);
        var createdTwoDaysBeforeCutoff = LocalDateTime.of(2027, 1, 7, 12, 0);

        assertEquals(LocalDateTime.of(2027, 1, 9, 0, 0),
                policy.holdExpiresAt(START_DATE, createdBeforeCutoff));
        assertEquals(LocalDateTime.of(2027, 1, 8, 12, 0),
                policy.holdExpiresAt(START_DATE, createdTwoDaysBeforeCutoff));
    }

    @Test
    void releasingSeatDoesNotReopenRegistrationAtOrAfterCutoff() {
        var beforeCutoff = new ClassRegistrationWindow(Clock.fixed(
                Instant.parse("2027-01-08T16:59:59Z"), VIETNAM));
        var atCutoff = new ClassRegistrationWindow(Clock.fixed(
                Instant.parse("2027-01-08T17:00:00Z"), VIETNAM));

        assertEquals(ClassStatus.OPEN, beforeCutoff.statusAfterSeatRelease(ClassStatus.FULL, START_DATE));
        assertEquals(ClassStatus.REGISTRATION_CLOSED,
                atCutoff.statusAfterSeatRelease(ClassStatus.FULL, START_DATE));
        assertEquals(ClassStatus.CLOSED,
                atCutoff.statusAfterSeatRelease(ClassStatus.CLOSED, START_DATE));
    }
}
