package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveAttendanceService {

    private final RoomParticipantRepository participantRepository;
    private final ClassAttendanceRepository attendanceRepository;
    private final ScheduledSessionRepository sessionRepository;
    private final AccountRepository accountRepository;
    private final CourseEnrollmentRepository enrollmentRepository;

    /**
     * Classify participant attendance status based on duration, start time, and end time.
     */
    public AttendanceStatus classifyAttendanceStatus(
            int attendedSeconds,
            int scheduledTotalSeconds,
            LocalDateTime firstJoinTime,
            LocalDateTime lastLeaveTime,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd) {

        if (scheduledTotalSeconds <= 0) {
            scheduledTotalSeconds = 5400; // default 90 mins
        }

        double rate = ((double) attendedSeconds / scheduledTotalSeconds) * 100.0;

        if (rate < 30.0) {
            return AttendanceStatus.ABSENT_UNEXCUSED;
        }

        boolean isLate = firstJoinTime != null && scheduledStart != null &&
                firstJoinTime.isAfter(scheduledStart.plusMinutes(15));

        boolean leftEarly = lastLeaveTime != null && scheduledEnd != null &&
                lastLeaveTime.isBefore(scheduledEnd.minusMinutes(15));

        if (isLate && !leftEarly) {
            return AttendanceStatus.LATE;
        } else if (leftEarly && !isLate) {
            return AttendanceStatus.LEFT_EARLY;
        } else if (isLate && leftEarly) {
            return AttendanceStatus.LATE;
        }

        return AttendanceStatus.PRESENT;
    }

    /**
     * Finalize attendance when a room closes or is finalized.
     * Evaluates room participants, UPSERTs into class_attendances, and recalculates enrollment metrics.
     */
    @Transactional
    public void finalizeRoomAttendance(LiveRoom room) {
        ScheduledSession session = sessionRepository.findById(room.getSessionId()).orElse(null);
        if (session == null) {
            log.warn("Cannot finalize attendance: ScheduledSession {} not found for live room {}", room.getSessionId(), room.getId());
            return;
        }

        LocalDateTime scheduledStart = session.getSessionDate().atTime(session.getStartTime());
        LocalDateTime scheduledEnd = session.getSessionDate().atTime(session.getEndTime());
        int scheduledTotalSeconds = (int) Math.max(60, Duration.between(scheduledStart, scheduledEnd).getSeconds());

        List<RoomParticipant> participants = participantRepository.findByRoomIdAndRole(room.getId(), "STUDENT");

        for (RoomParticipant p : participants) {
            AttendanceStatus status = classifyAttendanceStatus(
                    p.getTotalDurationSeconds(),
                    scheduledTotalSeconds,
                    p.getFirstJoinTime(),
                    p.getLastLeaveTime(),
                    scheduledStart,
                    scheduledEnd
            );

            p.setAttendanceStatus(status.name());
            participantRepository.save(p);

            upsertClassAttendance(session, p.getUserId(), status, p.getTotalDurationSeconds(), scheduledTotalSeconds);
        }

        recalculateEnrollmentMetrics(session.getCourseClass().getId());
    }

    private void upsertClassAttendance(ScheduledSession session, Long studentId, AttendanceStatus status, int attendedSec, int totalSec) {
        Long classId = session.getCourseClass().getId();
        Integer sessionOrder = session.getSessionNumber();

        Optional<ClassAttendance> existing = attendanceRepository
                .findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(classId, studentId, sessionOrder);

        double rate = Math.min(100.0, ((double) attendedSec / totalSec) * 100.0);
        String note = String.format("Điểm danh trực tuyến LiveKit: %d phút (%.1f%%)", attendedSec / 60, rate);

        if (existing.isPresent()) {
            ClassAttendance att = existing.get();
            att.setStatus(status);
            att.setAttendanceType("ONLINE");
            att.setNotes(note);
            attendanceRepository.save(att);
        } else {
            Account studentRef = accountRepository.findById(studentId).orElse(null);
            if (studentRef != null) {
                ClassAttendance att = ClassAttendance.builder()
                        .courseClass(session.getCourseClass())
                        .student(studentRef)
                        .scheduledSession(session)
                        .sessionOrder(sessionOrder)
                        .attendanceDate(session.getSessionDate())
                        .status(status)
                        .attendanceType("ONLINE")
                        .notes(note)
                        .build();
                attendanceRepository.save(att);
            }
        }
    }

    private void recalculateEnrollmentMetrics(Long classId) {
        List<CourseEnrollment> enrollments = enrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);
        for (CourseEnrollment enrollment : enrollments) {
            Long studentId = enrollment.getAccountId();
            if (studentId == null) continue;

            List<ClassAttendance> attendances = attendanceRepository
                    .findByCourseClassIdAndStudentIdAndIsDeletedFalseOrderBySessionOrderAsc(classId, studentId);

            if (attendances.isEmpty()) continue;

            long totalSessionsHeld = attendances.size();
            long attended = attendances.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.PRESENT
                            || a.getStatus() == AttendanceStatus.LATE
                            || a.getStatus() == AttendanceStatus.LEFT_EARLY)
                    .count();

            double rate = Math.round((attended * 100.0 / totalSessionsHeld) * 10.0) / 10.0;
            enrollment.setAttendanceRate(rate);

            boolean consecutiveAbsence = false;
            int countConsecutive = 0;
            for (int i = attendances.size() - 1; i >= 0; i--) {
                if (attendances.get(i).getStatus() == AttendanceStatus.ABSENT_UNEXCUSED) {
                    countConsecutive++;
                    if (countConsecutive >= 2) {
                        consecutiveAbsence = true;
                        break;
                    }
                } else {
                    break;
                }
            }

            if (rate < 75.0 || consecutiveAbsence) {
                enrollment.setAcademicStatus(AcademicStatus.AT_RISK);
                enrollment.setRiskWarningLevel(RiskWarningLevel.WARNING_ATTENDANCE);
                enrollment.setRiskNotes("Cảnh báo vắng học: Chuyên cần " + rate + "% hoặc vắng 2 buổi liên tiếp.");
            } else if (enrollment.getRiskWarningLevel() == RiskWarningLevel.WARNING_ATTENDANCE) {
                enrollment.setAcademicStatus(AcademicStatus.ACTIVE);
                enrollment.setRiskWarningLevel(RiskWarningLevel.NORMAL);
            }

            enrollmentRepository.save(enrollment);
        }
    }
}

