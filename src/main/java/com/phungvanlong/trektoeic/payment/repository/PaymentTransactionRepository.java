package com.phungvanlong.trektoeic.payment.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.enums.ReconciliationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long>, JpaSpecificationExecutor<PaymentTransaction> {

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Optional<PaymentTransaction> findByTransactionCode(String transactionCode);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Optional<PaymentTransaction> findByReferenceCode(String referenceCode);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Optional<PaymentTransaction> findByGatewayRequestId(String gatewayRequestId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT t FROM PaymentTransaction t WHERE t.id = :id")
    Optional<PaymentTransaction> findByIdWithLock(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT t FROM PaymentTransaction t WHERE t.referenceCode = :referenceCode")
    Optional<PaymentTransaction> findByReferenceCodeWithLock(@Param("referenceCode") String referenceCode);

    Optional<PaymentTransaction> findFirstByEnrollmentIdAndStatusAndExpiresAtAfter(
            Long enrollmentId,
            PaymentStatus status,
            LocalDateTime expiresAt
    );

    Optional<PaymentTransaction> findFirstByEnrollmentIdAndMethodMethodCodeAndStatusAndExpiresAtAfter(
            Long enrollmentId,
            String methodCode,
            PaymentStatus status,
            LocalDateTime expiresAt
    );

    List<PaymentTransaction> findByEnrollmentId(Long enrollmentId);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Optional<PaymentTransaction> findTopByEnrollmentIdOrderByCreatedAtDesc(Long enrollmentId);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Page<PaymentTransaction> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Page<PaymentTransaction> findByAccountIdAndStatusOrderByCreatedAtDesc(Long accountId, PaymentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Page<PaymentTransaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Page<PaymentTransaction> findByStatusOrderByCreatedAtDesc(PaymentStatus status, Pageable pageable);

    long countByStatus(PaymentStatus status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE PaymentTransaction t
            SET t.status = :failedStatus, t.note = :expirationNote, t.updatedAt = :now
            WHERE t.status = :pendingStatus
              AND t.expiresAt <= :now
              AND t.method.methodCode IN :methodCodes
            """)
    int failExpiredOnlineTransactions(
            @Param("pendingStatus") PaymentStatus pendingStatus,
            @Param("failedStatus") PaymentStatus failedStatus,
            @Param("methodCodes") List<String> methodCodes,
            @Param("now") LocalDateTime now,
            @Param("expirationNote") String expirationNote
    );

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM PaymentTransaction t WHERE t.status = 'SUCCESS'")
    BigDecimal sumSuccessfulPaymentAmount();

    boolean existsByEnrollmentIdAndStatus(Long enrollmentId, PaymentStatus status);

    @Query(value = """
            SELECT TO_CHAR(DATE_TRUNC('month', paid_at), 'YYYY-MM') AS month,
                   COALESCE(SUM(amount), 0) AS revenue
            FROM payment_transaction
            WHERE status = 'SUCCESS' AND paid_at >= :start
            GROUP BY DATE_TRUNC('month', paid_at)
            ORDER BY DATE_TRUNC('month', paid_at)
            """, nativeQuery = true)
    List<Object[]> sumSuccessfulRevenueByMonthSince(@Param("start") LocalDateTime start);

    @Query(value = """
            SELECT TO_CHAR(DATE(paid_at), 'YYYY-MM-DD') AS day,
                   COALESCE(SUM(amount), 0) AS revenue
            FROM payment_transaction
            WHERE status = 'SUCCESS' AND paid_at >= :start
            GROUP BY DATE(paid_at)
            ORDER BY DATE(paid_at)
            """, nativeQuery = true)
    List<Object[]> sumSuccessfulRevenueByDaySince(@Param("start") LocalDateTime start);

    long countByReconciliationTypeAndStatus(ReconciliationType type, PaymentStatus status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM PaymentTransaction t WHERE t.reconciliationType = :type AND t.status = :status")
    BigDecimal sumAmountByReconciliationTypeAndStatus(@Param("type") ReconciliationType type, @Param("status") PaymentStatus status);
}
