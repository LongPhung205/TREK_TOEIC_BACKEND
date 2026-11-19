package com.phungvanlong.trektoeic.payment.repository;

import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByTransactionCode(String transactionCode);

    Optional<PaymentTransaction> findByReferenceCode(String referenceCode);

    List<PaymentTransaction> findByEnrollmentId(Long enrollmentId);

    Optional<PaymentTransaction> findTopByEnrollmentIdOrderByCreatedAtDesc(Long enrollmentId);

    Page<PaymentTransaction> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);

    Page<PaymentTransaction> findByAccountIdAndStatusOrderByCreatedAtDesc(Long accountId, PaymentStatus status, Pageable pageable);

    Page<PaymentTransaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<PaymentTransaction> findByStatusOrderByCreatedAtDesc(PaymentStatus status, Pageable pageable);

    long countByStatus(PaymentStatus status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM PaymentTransaction t WHERE t.status = 'SUCCESS'")
    java.math.BigDecimal sumSuccessfulPaymentAmount();
}
