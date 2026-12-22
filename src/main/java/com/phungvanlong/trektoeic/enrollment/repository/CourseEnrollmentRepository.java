package com.phungvanlong.trektoeic.enrollment.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.enums.RiskWarningLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for CourseEnrollment.
 */
@Repository
public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {

    @EntityGraph(attributePaths = {"courseClass", "courseClass.course", "voucher"})
    Optional<CourseEnrollment> findByEnrollmentCodeAndIsDeletedFalse(String enrollmentCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT e FROM CourseEnrollment e WHERE e.id = :id AND e.isDeleted = false")
    Optional<CourseEnrollment> findByIdWithLock(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT e FROM CourseEnrollment e WHERE e.enrollmentCode = :enrollmentCode AND e.isDeleted = false")
    Optional<CourseEnrollment> findByEnrollmentCodeWithLock(@Param("enrollmentCode") String enrollmentCode);

    boolean existsByEnrollmentCode(String enrollmentCode);

    @EntityGraph(attributePaths = {"courseClass", "courseClass.course", "voucher"})
    Page<CourseEnrollment> findByAccountIdAndIsDeletedFalseOrderByCreatedAtDesc(Long accountId, Pageable pageable);

    /**
     * Check if an active enrollment already exists for this class by accountId, email, or phone number.
     * Prevents duplicate bookings from both logged-in users and guest visitors.
     */
    @Query("SELECT COUNT(e) > 0 FROM CourseEnrollment e " +
           "WHERE e.courseClass.id = :classId " +
           "AND e.isDeleted = false " +
           "AND e.status IN (:activeStatuses) " +
           "AND (" +
           "     (:accountId IS NOT NULL AND e.accountId = :accountId) " +
           "     OR LOWER(e.studentEmail) = LOWER(:email) " +
           "     OR e.studentPhone = :phone" +
           ")")
    boolean existsActiveEnrollment(
            @Param("classId") Long classId,
            @Param("accountId") Long accountId,
            @Param("email") String email,
            @Param("phone") String phone,
            @Param("activeStatuses") List<EnrollmentStatus> activeStatuses
    );

    /**
     * Find all expired pending enrollments for background scheduled cleanup.
     */
    List<CourseEnrollment> findByStatusAndHoldExpiresAtBeforeAndIsDeletedFalse(
            EnrollmentStatus status,
            LocalDateTime now
    );

    long countByStatusAndIsDeletedFalse(EnrollmentStatus status);

    long countByIsDeletedFalse();

    @Query("SELECT COALESCE(SUM(e.finalFee), 0) FROM CourseEnrollment e WHERE e.status = :status AND e.isDeleted = false")
    BigDecimal sumFinalFeeByStatus(@Param("status") EnrollmentStatus status);

    @Query(value = """
            SELECT COALESCE(SUM(e.final_fee), 0)
            FROM course_enrollment e
            WHERE e.status = 'PAID' AND e.is_deleted = false
              AND NOT EXISTS (SELECT 1 FROM payment_transaction t
                              WHERE t.enrollment_id = e.id AND t.status = 'SUCCESS')
            """, nativeQuery = true)
    BigDecimal sumPaidEnrollmentWithoutSuccessfulTransaction();

    @Query(value = """
            SELECT COUNT(*)
            FROM course_enrollment e
            WHERE e.status = 'PAID' AND e.is_deleted = false
              AND NOT EXISTS (SELECT 1 FROM payment_transaction t
                              WHERE t.enrollment_id = e.id AND t.status = 'SUCCESS')
            """, nativeQuery = true)
    long countPaidEnrollmentsWithoutSuccessfulTransaction();

    List<CourseEnrollment> findTop10ByIsDeletedFalseOrderByCreatedAtDesc();

    List<CourseEnrollment> findByCourseClassIdAndStatusAndIsDeletedFalse(Long classId, EnrollmentStatus status);

    List<CourseEnrollment> findByCourseClassIdAndIsDeletedFalse(Long classId);

    Optional<CourseEnrollment> findByCourseClassIdAndAccountIdAndIsDeletedFalse(Long classId, Long accountId);

    Optional<CourseEnrollment> findFirstByCourseClassIdAndAccountIdAndIsDeletedFalseOrderByCreatedAtDesc(Long classId, Long accountId);

    List<CourseEnrollment> findByCourseClassIdAndRiskWarningLevelNotAndIsDeletedFalse(
            Long classId,
            RiskWarningLevel riskWarningLevel
    );
}
