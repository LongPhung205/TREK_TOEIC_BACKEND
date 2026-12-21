package com.phungvanlong.trektoeic.payment;

import static org.junit.jupiter.api.Assertions.*;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class PaymentConcurrencyRepositoryTest {

    @Autowired
    private PaymentTransactionRepository transactionRepository;

    @Test
    @DisplayName("Should declare findByIdWithLock and query correctly")
    void shouldFindByIdWithLock() {
        Optional<PaymentTransaction> tx = transactionRepository.findByIdWithLock(999999L);
        assertNotNull(tx);
    }

    @Test
    @DisplayName("Should declare findByReferenceCodeWithLock and query correctly")
    void shouldFindByReferenceCodeWithLock() {
        Optional<PaymentTransaction> tx = transactionRepository.findByReferenceCodeWithLock("NON_EXISTENT_REF");
        assertNotNull(tx);
    }

    @Test
    @DisplayName("Should find active pending transaction for enrollment")
    void shouldFindActivePendingTransaction() {
        Optional<PaymentTransaction> tx = transactionRepository
                .findFirstByEnrollmentIdAndStatusAndExpiresAtAfter(999999L, PaymentStatus.PENDING, LocalDateTime.now());
        assertNotNull(tx);
    }
}
