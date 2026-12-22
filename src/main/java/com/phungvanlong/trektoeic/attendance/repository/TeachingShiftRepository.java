package com.phungvanlong.trektoeic.attendance.repository;

import jakarta.persistence.LockModeType;

import com.phungvanlong.trektoeic.attendance.entity.TeachingShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TeachingShiftRepository extends JpaRepository<TeachingShift, Long> {

    @Query("SELECT s FROM TeachingShift s LEFT JOIN FETCH s.teacher t LEFT JOIN FETCH t.userProfile LEFT JOIN FETCH s.campus LEFT JOIN FETCH s.classSession cs LEFT JOIN FETCH cs.courseClass cc " +
            "WHERE s.isDeleted = false AND (cs IS NULL OR cc.isDeleted = false) " +
            "AND s.scheduledStartTime >= :fromTime AND s.scheduledStartTime <= :toTime " +
            "AND (:campusId IS NULL OR s.campus.id = :campusId) ORDER BY t.id, s.scheduledStartTime")
    List<TeachingShift> findAdminCalendarShifts(@Param("fromTime") LocalDateTime fromTime,
                                               @Param("toTime") LocalDateTime toTime,
                                               @Param("campusId") Long campusId);

    List<TeachingShift> findByTeacherIdAndScheduledStartTimeBetweenAndIsDeletedFalseOrderByScheduledStartTimeAsc(
            Long teacherId,
            LocalDateTime start,
            LocalDateTime end
    );

    List<TeachingShift> findByTeacherIdAndIsDeletedFalseOrderByScheduledStartTimeDesc(Long teacherId);

    Optional<TeachingShift> findByIdAndTeacherIdAndIsDeletedFalse(Long id, Long teacherId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM TeachingShift s WHERE s.id = :id AND s.teacher.id = :teacherId AND s.isDeleted = false")
    Optional<TeachingShift> findByIdAndTeacherIdWithLock(@Param("id") Long id, @Param("teacherId") Long teacherId);

    @Query("SELECT s FROM TeachingShift s " +
            "WHERE s.teacher.id = :teacherId " +
            "AND s.isDeleted = false " +
            "AND s.scheduledStartTime <= :toTime " +
            "AND s.scheduledEndTime >= :fromTime " +
            "ORDER BY s.scheduledStartTime ASC")
    List<TeachingShift> findActiveShiftsForTeacher(
            @Param("teacherId") Long teacherId,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime
    );

    List<TeachingShift> findByCampusIdAndScheduledStartTimeBetweenAndIsDeletedFalse(
            Long campusId,
            LocalDateTime start,
            LocalDateTime end
    );

    Optional<TeachingShift> findByClassSessionIdAndIsDeletedFalse(Long classSessionId);

    boolean existsByClassSessionIdAndIsDeletedFalse(Long classSessionId);
}
