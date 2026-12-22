package com.phungvanlong.trektoeic.attendance.repository;

import jakarta.persistence.LockModeType;

import com.phungvanlong.trektoeic.attendance.entity.AttendanceAdjustment;
import com.phungvanlong.trektoeic.attendance.enums.ApprovalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceAdjustmentRepository extends JpaRepository<AttendanceAdjustment, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AttendanceAdjustment a WHERE a.id = :id")
    Optional<AttendanceAdjustment> findByIdWithLock(@Param("id") Long id);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "reviewedBy", "reviewedBy.userProfile", "attendance", "shift"})
    List<AttendanceAdjustment> findByTeacherIdOrderByCreatedAtDesc(Long teacherId);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "reviewedBy", "reviewedBy.userProfile", "attendance", "shift"})
    Page<AttendanceAdjustment> findByApprovalStatusOrderByCreatedAtDesc(
            ApprovalStatus approvalStatus,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "reviewedBy", "reviewedBy.userProfile", "attendance", "shift"})
    Page<AttendanceAdjustment> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
