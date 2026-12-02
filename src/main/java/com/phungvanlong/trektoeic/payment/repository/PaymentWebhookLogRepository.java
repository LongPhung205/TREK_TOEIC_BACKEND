package com.phungvanlong.trektoeic.payment.repository;

import com.phungvanlong.trektoeic.payment.entity.PaymentWebhookLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentWebhookLogRepository extends JpaRepository<PaymentWebhookLog, Long> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    Optional<PaymentWebhookLog> findByIdempotencyKey(String idempotencyKey);

    Page<PaymentWebhookLog> findAllByOrderByReceivedAtDesc(Pageable pageable);
}
