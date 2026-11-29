package com.phungvanlong.trektoeic.payment.repository;

import com.phungvanlong.trektoeic.payment.entity.PaymentReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt, Long> {

    Optional<PaymentReceipt> findByReceiptCode(String receiptCode);

    Optional<PaymentReceipt> findByTransactionId(Long transactionId);

    Optional<PaymentReceipt> findByTransactionTransactionCode(String transactionCode);
}
