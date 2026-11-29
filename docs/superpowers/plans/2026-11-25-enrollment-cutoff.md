# Seat Hold and Registration Cutoff Plan

**Goal:** Limit each seat reservation to at most 24 hours and stop new registrations one calendar day before class starts.

**Architecture:** Derive a registration cutoff from the class start date and Vietnam time, enforce it synchronously while holding the class lock, and add a distinct `REGISTRATION_CLOSED` class lifecycle state for the scheduled display transition. The expiry scheduler releases pending seats without reopening registration after cutoff.

**Tech Stack:** Java, Spring Boot, Spring Data JPA, PostgreSQL, JUnit 5, Mockito; Angular frontend in the separate `Frontend/trektoeic` repository.

**Spec:** `docs/superpowers/plans/2026-11-25-remediation-spec.md` (Seat reservation and registration window). The D-1 00:00 Asia/Ho_Chi_Minh cutoff is the implemented policy.

## Global Constraints

- Maximum seat hold: 24 hours; actual expiry is the earlier of 24 hours after reservation and the registration cutoff.
- Cutoff: 00:00 Asia/Ho_Chi_Minh on the calendar day before `startDate`.
- Backend checks enforce the cutoff even if a scheduler or frontend is stale.
- Registration closure must not prevent the class from transitioning to `IN_PROGRESS` on its start date.

## Review Focus

- Reservation immediately before cutoff gets only the remaining time, never more than 24 hours.
- Reservation exactly at or after cutoff is rejected, including when the class row still says `OPEN` due scheduler delay.
- A seat release at/after cutoff never reopens a class.
- A late payment after hold expiry does not silently restore a seat or reopen registration.
- Start-date edits and manual class closure cannot accidentally reopen a class past cutoff.

---

### Task 1: Centralize the registration cutoff policy

**Files:**
- Create: `src/main/java/com/phungvanlong/trektoeic/course/service/ClassRegistrationWindow.java` (or the existing course policy location)
- Test: `src/test/java/com/phungvanlong/trektoeic/course/ClassRegistrationWindowTest.java`

- [x] Add tests `cutoffIsMidnightVietnamTimeOnPreviousCalendarDay`, `isClosedAtCutoff`, and `holdExpiryUsesEarlierOfTwentyFourHoursOrCutoff`.
- [x] Define `LocalDateTime registrationCutoff(LocalDate startDate)` and `LocalDateTime holdExpiresAt(LocalDate startDate, LocalDateTime createdAt)` in `ClassRegistrationWindow`; inject a `Clock` fixed to `Asia/Ho_Chi_Minh` so tests can pin the exact boundary.
- [x] Use `Asia/Ho_Chi_Minh` explicitly; avoid dependence on the server machine's default timezone.
- [x] Run the policy tests across before-cutoff, exact-cutoff, and after-cutoff instants.

### Task 2: Enforce cutoff and hold expiry in enrollment creation

**Files:**
- Modify: `src/main/java/com/phungvanlong/trektoeic/enrollment/service/impl/EnrollmentServiceImpl.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/course/enums/ClassStatus.java`
- Test: `src/test/java/com/phungvanlong/trektoeic/enrollment/service/EnrollmentServiceTest.java`

- [x] Add cutoff-rejection and policy expiry tests; the shared policy tests cover the 24-hour cap.
- [x] Under the existing pessimistic class lock, reject reservations if the cutoff has passed even when status is still `OPEN` or `FULL`.
- [x] Set `holdExpiresAt` through the shared policy, not a separate inline date calculation.
- [x] Add `REGISTRATION_CLOSED` for the D-1 state while preserving `CLOSED` for manual/cancelled classes.
- [x] Run enrollment service tests for capacity, duplicate signup, and cutoff boundaries.

### Task 3: Close registration and safely release expired holds

**Files:**
- Modify: `src/main/java/com/phungvanlong/trektoeic/enrollment/scheduler/EnrollmentScheduler.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/course/service/impl/CourseServiceImpl.java`
- Modify: `src/main/java/com/phungvanlong/trektoeic/student/service/impl/AcademicRequestServiceImpl.java` only where a seat release can reopen a class
- Test: `src/test/java/com/phungvanlong/trektoeic/enrollment/EnrollmentSchedulerTest.java`

- [x] Add tests for D-1 closure, seat release status, and start-date transition.
- [x] Add a scheduled transition that marks eligible `OPEN`/`FULL` classes `REGISTRATION_CLOSED` at cutoff; keep the synchronous creation guard as the source of correctness.
- [x] Extend the start-date transition so `REGISTRATION_CLOSED` becomes `IN_PROGRESS`, while manually `CLOSED` classes stay closed.
- [x] When reclaiming a seat, reopen `FULL` only if the current time is before cutoff; never overwrite registration-closed or manually closed states.
- [x] Route late payment for expired/cancelled enrollments to manual review/refund; do not use the existing automatic seat reallocation after cutoff.
- [x] Run scheduler tests around the cutoff and verify seat count, voucher count, and class status remain consistent.

### Task 4: Align class listing and enrollment UI

Backend-only execution updated the lifecycle status and server-side rejection. Frontend CTA and confirmation copy remain for the separate Frontend repository.

**Files:**
- Modify relevant class DTO/mapper and class-list endpoint in `Backend`.
- Modify: `Frontend/trektoeic` class catalog and enrollment flow.
- Test: class DTO/controller tests and frontend component/service tests in their respective repositories.

- [ ] Add tests proving public class responses expose the closed-for-registration state and that an enrollment CTA is disabled at/after cutoff.
- [ ] Show the cutoff and remaining hold expiry consistently in the class detail and reservation confirmation views.
- [ ] Handle backend cutoff errors as a normal closed-registration state and refresh class availability instead of showing a generic failure.
- [ ] Verify the separate Backend and Frontend repositories each have only their intended changes.
