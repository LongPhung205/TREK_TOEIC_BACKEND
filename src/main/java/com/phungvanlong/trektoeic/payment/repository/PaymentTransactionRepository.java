package com.phungvanlong.trektoeic.payment.repository;

import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Optional<PaymentTransaction> findByTransactionCode(String transactionCode);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.courseClass", "enrollment.courseClass.course", "account", "method"})
    Optional<PaymentTransaction> findByReferenceCode(String referenceCode);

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

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM PaymentTransaction t WHERE t.status = 'SUCCESS'")
    BigDecimal sumSuccessfulPaymentAmount();
}
