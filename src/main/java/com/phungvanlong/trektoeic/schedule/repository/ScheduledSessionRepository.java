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
import java.util.Optional;

@Repository
public interface ScheduledSessionRepository extends JpaRepository<ScheduledSession, Long>, JpaSpecificationExecutor<ScheduledSession> {

    List<ScheduledSession> findByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(Long classId);

    Optional<ScheduledSession> findFirstByCourseClassIdAndIsDeletedFalseOrderBySessionNumberAsc(Long classId);

    List<ScheduledSession> findByCourseClassIdAndSessionDateBetweenAndIsDeletedFalseOrderBySessionDateAscStartTimeAsc(
            Long classId, LocalDate startDate, LocalDate endDate);

    List<ScheduledSession> findBySessionDateBetweenAndIsDeletedFalseOrderBySessionDateAscStartTimeAsc(
            LocalDate startDate, LocalDate endDate);

    @Query("""
        SELECT s FROM ScheduledSession s
        JOIN FETCH s.courseClass c
        JOIN FETCH c.course co
        LEFT JOIN FETCH s.teacher t
        LEFT JOIN FETCH t.userProfile up
        LEFT JOIN FETCH s.classroom r
        WHERE s.sessionDate BETWEEN :startDate AND :endDate
          AND s.isDeleted = false
          AND c.isDeleted = false
          AND (:campus IS NULL OR (r IS NOT NULL AND r.campus = :campus))
        ORDER BY s.sessionDate ASC, s.startTime ASC
    """)
    List<ScheduledSession> findWeeklySessionsWithDetails(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("campus") String campus
    );

    long countByCourseClassIdAndStatusAndIsDeletedFalse(Long classId, SessionStatus status);

    @Query("SELECT s.courseClass.id, COUNT(s) FROM ScheduledSession s WHERE s.courseClass.id IN :classIds AND s.status = :status AND s.isDeleted = false GROUP BY s.courseClass.id")
    List<Object[]> countSessionsByClassIdsAndStatus(@Param("classIds") List<Long> classIds, @Param("status") SessionStatus status);

    @Query("SELECT s.courseClass.id, MIN(s.sessionDate) FROM ScheduledSession s WHERE s.courseClass.id IN :classIds AND s.isDeleted = false GROUP BY s.courseClass.id")
    List<Object[]> findFirstSessionDatesByClassIds(@Param("classIds") List<Long> classIds);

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

    @Query("""
        SELECT s FROM ScheduledSession s
        JOIN FETCH s.courseClass c
        JOIN FETCH c.course co
        LEFT JOIN FETCH s.teacher t
        LEFT JOIN FETCH t.userProfile up
        LEFT JOIN FETCH s.classroom r
        WHERE s.teacher.id = :teacherId
          AND s.sessionDate BETWEEN :startDate AND :endDate
          AND s.isDeleted = false
          AND c.isDeleted = false
        ORDER BY s.sessionDate ASC, s.startTime ASC
    """)
    List<ScheduledSession> findTeacherSessionsBetween(
            @Param("teacherId") Long teacherId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT COUNT(s) FROM ScheduledSession s WHERE s.teacher.id = :teacherId AND s.status = :status AND s.isDeleted = false AND s.courseClass.isDeleted = false")
    long countByTeacherIdAndStatusAndIsDeletedFalse(@Param("teacherId") Long teacherId, @Param("status") SessionStatus status);

    @Query("SELECT COUNT(s) FROM ScheduledSession s WHERE s.teacher.id = :teacherId AND s.isDeleted = false AND s.courseClass.isDeleted = false")
    long countByTeacherIdAndIsDeletedFalse(@Param("teacherId") Long teacherId);

    @Query("SELECT COUNT(s) FROM ScheduledSession s WHERE s.teacher.id = :teacherId AND s.sessionDate BETWEEN :startDate AND :endDate AND s.isDeleted = false AND s.courseClass.isDeleted = false")
    long countByTeacherIdAndSessionDateBetweenAndIsDeletedFalse(@Param("teacherId") Long teacherId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT COUNT(s) FROM ScheduledSession s WHERE s.teacher.id = :teacherId AND s.sessionDate = :sessionDate AND s.isDeleted = false AND s.courseClass.isDeleted = false")
    long countByTeacherIdAndSessionDateAndIsDeletedFalse(@Param("teacherId") Long teacherId, @Param("sessionDate") LocalDate sessionDate);
}
