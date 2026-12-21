package com.phungvanlong.trektoeic.schedule.service;

import lombok.*;
import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Preventive validation engine for class schedules and sessions.
 * Intercepts capacity mismatches, room conflicts, and teacher double-bookings BEFORE persistence.
 */
@Slf4j
@Component
public class ScheduleConflictValidator {

    private final ScheduledSessionRepository scheduledSessionRepository;

    public ScheduleConflictValidator(ScheduledSessionRepository scheduledSessionRepository) {
        this.scheduledSessionRepository = scheduledSessionRepository;
    }

    /**
     * Validates that classroom capacity is sufficient for class max student capacity.
     */
    public void validateRoomCapacity(Classroom classroom, Integer maxStudents) {
        if (classroom != null && maxStudents != null && classroom.getCapacity() < maxStudents) {
            throw new AppException(
                    ErrorCode.SCHEDULE_CAPACITY_EXCEEDED,
                    String.format("Phòng %s có sức chứa (%d chỗ) nhỏ hơn sĩ số tối đa của lớp (%d học viên)",
                            classroom.getCode(), classroom.getCapacity(), maxStudents)
            );
        }
    }

    /**
     * Validates that room is not booked by any other scheduled session in the specified time window.
     */
    public void validateRoomAvailability(Long classroomId, LocalDate date, LocalTime startTime, LocalTime endTime, Long excludeSessionId) {
        if (classroomId == null || date == null || startTime == null || endTime == null) {
            return;
        }

        List<ScheduledSession> conflicts = scheduledSessionRepository.findConflictingSessionsForRoom(
                classroomId, date, startTime, endTime, excludeSessionId
        );

        if (!conflicts.isEmpty()) {
            ScheduledSession conflict = conflicts.get(0);
            String className = conflict.getCourseClass() != null ? conflict.getCourseClass().getClassCode() : "N/A";
            throw new AppException(
                    ErrorCode.SCHEDULE_ROOM_CONFLICT,
                    String.format("Phòng học đã bị trùng vào ngày %s khung giờ %s - %s với lớp %s (Buổi %d)",
                            date, conflict.getStartTime(), conflict.getEndTime(), className, conflict.getSessionNumber())
            );
        }
    }

    /**
     * Validates that teacher is not assigned to teach another class in the specified time window.
     */
    public void validateTeacherAvailability(Long teacherId, LocalDate date, LocalTime startTime, LocalTime endTime, Long excludeSessionId) {
        if (teacherId == null || date == null || startTime == null || endTime == null) {
            return;
        }

        List<ScheduledSession> conflicts = scheduledSessionRepository.findConflictingSessionsForTeacher(
                teacherId, date, startTime, endTime, excludeSessionId
        );

        if (!conflicts.isEmpty()) {
            ScheduledSession conflict = conflicts.get(0);
            String className = conflict.getCourseClass() != null ? conflict.getCourseClass().getClassCode() : "N/A";
            throw new AppException(
                    ErrorCode.SCHEDULE_TEACHER_CONFLICT,
                    String.format("Giảng viên đã có lịch giảng dạy vào ngày %s khung giờ %s - %s tại lớp %s (Buổi %d)",
                            date, conflict.getStartTime(), conflict.getEndTime(), className, conflict.getSessionNumber())
            );
        }
    }

    /**
     * Returns true if room is already booked in the time window.
     */
    public boolean hasRoomConflict(Long classroomId, LocalDate date, LocalTime startTime, LocalTime endTime, Long excludeSessionId) {
        if (classroomId == null || date == null || startTime == null || endTime == null) {
            return false;
        }
        return !scheduledSessionRepository.findConflictingSessionsForRoom(
                classroomId, date, startTime, endTime, excludeSessionId
        ).isEmpty();
    }

    /**
     * Returns true if teacher is already assigned in the time window.
     */
    public boolean hasTeacherConflict(Long teacherId, LocalDate date, LocalTime startTime, LocalTime endTime, Long excludeSessionId) {
        if (teacherId == null || date == null || startTime == null || endTime == null) {
            return false;
        }
        return !scheduledSessionRepository.findConflictingSessionsForTeacher(
                teacherId, date, startTime, endTime, excludeSessionId
        ).isEmpty();
    }
}
