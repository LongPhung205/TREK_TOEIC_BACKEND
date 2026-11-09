package com.phungvanlong.trektoeic.schedule.repository;

import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface ScheduledSessionRepository extends JpaRepository<ScheduledSession, Long>, JpaSpecificationExecutor<ScheduledSession> {

    List<ScheduledSession> findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(Long classId);

    List<ScheduledSession> findByCourseClassIdAndSessionDateBetweenAndIsDeletedFalseOrderBySessionDateAscStartTimeAsc(
            Long classId, LocalDate startDate, LocalDate endDate);

    List<ScheduledSession> findBySessionDateBetweenAndIsDeletedFalseOrderBySessionDateAscStartTimeAsc(
            LocalDate startDate, LocalDate endDate);

    long countByCourseClassIdAndStatusAndIsDeletedFalse(Long classId, SessionStatus status);

    /**
     * Check for conflicting room bookings on a given date and time window.
     */
    @Query("""
        SELECT s FROM ScheduledSession s
        WHERE s.classroom.id = :classroomId
          AND s.sessionDate = :sessionDate
          AND s.status <> 'CANCELLED'
          AND s.isDeleted = false
          AND (:excludeSessionId IS NULL OR s.id <> :excludeSessionId)
          AND (s.startTime < :endTime AND s.endTime > :startTime)
    """)
    List<ScheduledSession> findConflictingSessionsForRoom(
            @Param("classroomId") Long classroomId,
            @Param("sessionDate") LocalDate sessionDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeSessionId") Long excludeSessionId
    );

    /**
     * Check for conflicting teacher assignments on a given date and time window.
     */
    @Query("""
        SELECT s FROM ScheduledSession s
        WHERE s.teacher.id = :teacherId
          AND s.sessionDate = :sessionDate
          AND s.status <> 'CANCELLED'
          AND s.isDeleted = false
          AND (:excludeSessionId IS NULL OR s.id <> :excludeSessionId)
          AND (s.startTime < :endTime AND s.endTime > :startTime)
    """)
    List<ScheduledSession> findConflictingSessionsForTeacher(
            @Param("teacherId") Long teacherId,
            @Param("sessionDate") LocalDate sessionDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeSessionId") Long excludeSessionId
    );

    void deleteByCourseClassId(Long classId);
}
