package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.attendance.entity.ClassAttendance;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceStatus;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.attendance.repository.ClassAttendanceRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveAttendanceService {

    private final RoomParticipantRepository participantRepository;
    private final ClassAttendanceRepository attendanceRepository;
    private final ScheduledSessionRepository sessionRepository;
    private final AccountRepository accountRepository;
    private final CourseEnrollmentRepository enrollmentRepository;

    @Transactional
    public void recordStudentJoin(LiveRoom room, Long studentId) {
        sessionRepository.findById(room.getSessionId()).ifPresent(session ->
            upsertClassAttendance(session, studentId, AttendanceStatus.PRESENT,
                "Đã vào phòng học trực tuyến LiveKit"));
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

        List<RoomParticipant> participants = participantRepository.findByRoomIdAndRole(room.getId(), "STUDENT");
        Map<Long, RoomParticipant> joinedStudents = participants.stream()
            .collect(Collectors.toMap(RoomParticipant::getUserId, Function.identity(), (first, duplicate) -> first));
        Long classId = session.getCourseClass().getId();
        List<CourseEnrollment> enrollments = enrollmentRepository
            .findByCourseClassIdAndStatusAndIsDeletedFalse(classId, EnrollmentStatus.PAID);
        if (enrollments.isEmpty()) {
            enrollments = enrollmentRepository.findByCourseClassIdAndIsDeletedFalse(classId);
        }

        for (CourseEnrollment enrollment : enrollments) {
            Long studentId = enrollment.getAccountId();
            if (studentId == null) continue;
            RoomParticipant participant = joinedStudents.get(studentId);
            AttendanceStatus status = participant == null
                ? AttendanceStatus.ABSENT_UNEXCUSED : AttendanceStatus.PRESENT;
            if (participant != null) {
                participant.setAttendanceStatus(status.name());
                participantRepository.save(participant);
            }
            upsertClassAttendance(session, studentId, status, participant == null
                ? "Không vào phòng học trực tuyến LiveKit"
                : "Đã vào phòng học trực tuyến LiveKit");
        }

        recalculateEnrollmentMetrics(session.getCourseClass().getId());
    }

    private void upsertClassAttendance(ScheduledSession session, Long studentId, AttendanceStatus status, String note) {
        Long classId = session.getCourseClass().getId();
        Integer sessionOrder = session.getSessionNumber();

        Optional<ClassAttendance> existing = attendanceRepository
                .findByCourseClassIdAndStudentIdAndSessionOrderAndIsDeletedFalse(classId, studentId, sessionOrder);

        if (existing.isPresent()) {
            ClassAttendance att = existing.get();
            if ("MANUAL".equals(att.getAttendanceType()) || att.getStatus() == AttendanceStatus.ABSENT_EXCUSED) {
                return;
            }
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

