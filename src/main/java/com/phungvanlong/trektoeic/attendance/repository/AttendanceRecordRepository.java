package com.phungvanlong.trektoeic.attendance.repository;

import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    Optional<AttendanceRecord> findByShiftId(Long shiftId);

    List<AttendanceRecord> findByTeacherIdAndCheckInTimeBetweenOrderByCheckInTimeDesc(
            Long teacherId,
            LocalDateTime start,
            LocalDateTime end
    );

    List<AttendanceRecord> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);

    @Query("SELECT r FROM AttendanceRecord r " +
            "WHERE (:campusId IS NULL OR r.campus.id = :campusId) " +
            "AND (:teacherId IS NULL OR r.teacher.id = :teacherId) " +
            "AND (:status IS NULL OR r.attendanceStatus = :status) " +
            "AND (:fromTime IS NULL OR r.checkInTime >= :fromTime) " +
            "AND (:toTime IS NULL OR r.checkInTime <= :toTime) " +
            "ORDER BY r.checkInTime DESC NULLS LAST")
    Page<AttendanceRecord> findByFilters(
            @Param("campusId") Long campusId,
            @Param("teacherId") Long teacherId,
            @Param("status") AttendanceRecordStatus status,
            @Param("fromTime") LocalDateTime fromTime,
            @Param("toTime") LocalDateTime toTime,
            Pageable pageable
    );
}
