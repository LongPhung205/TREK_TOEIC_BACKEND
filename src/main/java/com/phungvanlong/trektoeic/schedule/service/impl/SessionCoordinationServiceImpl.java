package com.phungvanlong.trektoeic.schedule.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.repository.ClassroomRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.schedule.dto.request.AssignSubstituteRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.CancelSessionRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.RescheduleSessionRequest;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableClassroomDto;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableTeacherDto;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.enums.SessionType;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.schedule.service.ScheduleConflictValidator;
import com.phungvanlong.trektoeic.schedule.service.SessionCoordinationService;
import com.phungvanlong.trektoeic.schedule.service.SessionNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionCoordinationServiceImpl implements SessionCoordinationService {

    private final ScheduledSessionRepository scheduledSessionRepository;
    private final AccountRepository accountRepository;
    private final ClassroomRepository classroomRepository;
    private final ScheduleConflictValidator conflictValidator;
    private final SessionNotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public List<AvailableTeacherDto> getAvailableTeachersForSession(Long sessionId) {
        ScheduledSession session = findSessionById(sessionId);

        List<Account> allTeachers = accountRepository.findActiveTeachers();

        return allTeachers.stream()
                .filter(t -> !Objects.equals(t.getId(), session.getTeacher().getId()))
                .filter(t -> scheduledSessionRepository.findConflictingSessionsForTeacher(
                        t.getId(),
                        session.getSessionDate(),
                        session.getStartTime(),
                        session.getEndTime(),
                        session.getId()
                ).isEmpty())
                .map(t -> AvailableTeacherDto.builder()
                        .id(t.getId())
                        .fullName(t.getUserProfile() != null ? t.getUserProfile().getFullName() : t.getEmail())
                        .email(t.getEmail())
                        .phone(t.getPhoneNumber())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailableClassroomDto> getAvailableClassrooms(
            Campus campus,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            Integer minCapacity
    ) {
        List<Classroom> rooms = (campus != null)
                ? classroomRepository.findByCampusAndIsDeletedFalse(campus)
                : classroomRepository.findByIsDeletedFalseOrderByCampusAscCodeAsc();

        return rooms.stream()
                .filter(r -> r.getStatus() == ClassroomStatus.AVAILABLE)
                .filter(r -> minCapacity == null || r.getCapacity() >= minCapacity)
                .filter(r -> scheduledSessionRepository.findConflictingSessionsForRoom(
                        r.getId(),
                        date,
                        startTime,
                        endTime,
                        null
                ).isEmpty())
                .map(r -> AvailableClassroomDto.builder()
                        .id(r.getId())
                        .code(r.getCode())
                        .campus(r.getCampus())
                        .capacity(r.getCapacity())
                        .roomType(r.getRoomType())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ScheduledSessionResponse assignSubstitute(Long sessionId, AssignSubstituteRequest request) {
        ScheduledSession session = findSessionById(sessionId);

        if (session.getStatus() == SessionStatus.CANCELLED) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Không thể xếp dạy thay cho ca học đã bị hủy");
        }
        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Không thể xếp dạy thay cho ca học đã kết thúc");
        }

        Account newTeacher = accountRepository.findById(request.getSubstituteTeacherId())
                .filter(a -> !a.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy giảng viên dạy thay"));

        // Validate teacher availability
        conflictValidator.validateTeacherAvailability(
                newTeacher.getId(),
                session.getSessionDate(),
                session.getStartTime(),
                session.getEndTime(),
                session.getId()
        );

        if (session.getOriginalTeacher() == null) {
            session.setOriginalTeacher(session.getTeacher());
        }

        session.setTeacher(newTeacher);
        session.setIsSubstitute(true);

        String note = (session.getNote() != null ? session.getNote() + " | " : "") +
                "[Dạy thay]: " + (request.getReason() != null ? request.getReason() : "Điều phối học vụ");
        session.setNote(note);

        ScheduledSession updated = scheduledSessionRepository.save(session);
        log.info("Assigned substitute teacher {} to session id {}", newTeacher.getId(), session.getId());

        // Notify asynchronously
        notificationService.notifySessionAdjustment(updated, "SUBSTITUTION", request.getReason());

        return mapSessionToResponse(updated);
    }

    @Override
    @Transactional
    public ScheduledSessionResponse rescheduleSession(Long sessionId, RescheduleSessionRequest request) {
        ScheduledSession session = findSessionById(sessionId);

        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Không thể đổi lịch ca học đã kết thúc");
        }

        if (request.getNewStartTime().isAfter(request.getNewEndTime())
                || request.getNewStartTime().equals(request.getNewEndTime())) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Giờ kết thúc phải sau giờ bắt đầu");
        }

        // Determine target teacher
        Account targetTeacher = session.getTeacher();
        if (request.getNewTeacherId() != null) {
            targetTeacher = accountRepository.findById(request.getNewTeacherId())
                    .filter(a -> !a.isDeleted())
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, "Không tìm thấy giảng viên"));
        }

        // Validate teacher availability on new date/time
        conflictValidator.validateTeacherAvailability(
                targetTeacher.getId(),
                request.getNewDate(),
                request.getNewStartTime(),
                request.getNewEndTime(),
                session.getId()
        );

        // Classroom assignment
        if (request.getNewClassroomId() != null) {
            Classroom newRoom = classroomRepository.findById(request.getNewClassroomId())
                    .filter(r -> !r.isDeleted())
                    .orElseThrow(() -> new AppException(ErrorCode.CLASSROOM_NOT_FOUND));

            conflictValidator.validateRoomCapacity(
                    newRoom,
                    session.getCourseClass().getMaxStudents()
            );

            conflictValidator.validateRoomAvailability(
                    newRoom.getId(),
                    request.getNewDate(),
                    request.getNewStartTime(),
                    request.getNewEndTime(),
                    session.getId()
            );

            session.setClassroom(newRoom);
        } else {
            session.setClassroom(null);
        }

        session.setSessionDate(request.getNewDate());
        session.setStartTime(request.getNewStartTime());
        session.setEndTime(request.getNewEndTime());
        session.setTeacher(targetTeacher);
        session.setSessionType(SessionType.MAKEUP);
        session.setStatus(SessionStatus.SCHEDULED);

        String note = (session.getNote() != null ? session.getNote() + " | " : "") +
                "[Đổi lịch/Học bù]: " + (request.getReason() != null ? request.getReason() : "Điều phối học vụ");
        session.setNote(note);

        ScheduledSession updated = scheduledSessionRepository.save(session);
        log.info("Rescheduled session id {} to {} {}-{}", session.getId(),
                request.getNewDate(), request.getNewStartTime(), request.getNewEndTime());

        // Notify asynchronously
        notificationService.notifySessionAdjustment(updated, "RESCHEDULE", request.getReason());

        return mapSessionToResponse(updated);
    }

    @Override
    @Transactional
    public ScheduledSessionResponse cancelSession(Long sessionId, CancelSessionRequest request) {
        ScheduledSession session = findSessionById(sessionId);

        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Không thể báo nghỉ ca học đã hoàn thành");
        }

        session.setStatus(SessionStatus.CANCELLED);
        String note = (session.getNote() != null ? session.getNote() + " | " : "") +
                "[Báo nghỉ]: " + (request.getReason() != null ? request.getReason() : "Theo quyết định của trung tâm");
        session.setNote(note);

        ScheduledSession updated = scheduledSessionRepository.save(session);
        log.info("Cancelled session id {}", session.getId());

        // Notify asynchronously
        notificationService.notifySessionAdjustment(updated, "CANCEL", request.getReason());

        return mapSessionToResponse(updated);
    }

    private ScheduledSession findSessionById(Long sessionId) {
        return scheduledSessionRepository.findById(sessionId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_SESSION_NOT_FOUND));
    }

    private ScheduledSessionResponse mapSessionToResponse(ScheduledSession session) {
        String teacherName = null;
        if (session.getTeacher() != null) {
            teacherName = session.getTeacher().getUserProfile() != null
                    ? session.getTeacher().getUserProfile().getFullName()
                    : session.getTeacher().getEmail();
        }

        String originalTeacherName = null;
        if (session.getOriginalTeacher() != null) {
            originalTeacherName = session.getOriginalTeacher().getUserProfile() != null
                    ? session.getOriginalTeacher().getUserProfile().getFullName()
                    : session.getOriginalTeacher().getEmail();
        }

        return ScheduledSessionResponse.builder()
                .id(session.getId())
                .classId(session.getCourseClass() != null ? session.getCourseClass().getId() : null)
                .classCode(session.getCourseClass() != null ? session.getCourseClass().getClassCode() : null)
                .className(session.getCourseClass() != null ? session.getCourseClass().getClassName() : null)
                .courseName(session.getCourseClass() != null && session.getCourseClass().getCourse() != null
                        ? session.getCourseClass().getCourse().getCourseName() : null)
                .learningFormat(session.getCourseClass() != null ? session.getCourseClass().getLearningFormat() : null)
                .sessionNumber(session.getSessionNumber())
                .sessionDate(session.getSessionDate())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .classroomId(session.getClassroom() != null ? session.getClassroom().getId() : null)
                .classroomCode(session.getClassroom() != null ? session.getClassroom().getCode() : null)
                .classroomCampus(session.getClassroom() != null ? session.getClassroom().getCampus() : null)
                .teacherId(session.getTeacher() != null ? session.getTeacher().getId() : null)
                .teacherName(teacherName)
                .originalTeacherId(session.getOriginalTeacher() != null ? session.getOriginalTeacher().getId() : null)
                .originalTeacherName(originalTeacherName)
                .isSubstitute(session.getIsSubstitute())
                .sessionType(session.getSessionType())
                .status(session.getStatus())
                .livekitRoomName(session.getLivekitRoomName())
                .note(session.getNote())
                .build();
    }
}
