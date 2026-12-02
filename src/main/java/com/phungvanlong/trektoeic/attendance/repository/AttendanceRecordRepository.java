package com.phungvanlong.trektoeic.attendance.repository;

import com.phungvanlong.trektoeic.attendance.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long>, JpaSpecificationExecutor<AttendanceRecord> {

    Optional<AttendanceRecord> findByShiftId(Long shiftId);

    List<AttendanceRecord> findByTeacherIdAndCheckInTimeBetweenOrderByCheckInTimeDesc(
            Long teacherId,
            LocalDateTime start,
            LocalDateTime end
    );

    List<AttendanceRecord> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);
}
