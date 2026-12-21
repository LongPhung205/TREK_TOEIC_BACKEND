package com.phungvanlong.trektoeic.payment.scheduler;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentTransactionExpirationScheduler {

    private static final List<String> ONLINE_METHOD_CODES = List.of("PAYOS", "SEPAY", "SEPAY_SANDBOX");
    private static final String EXPIRATION_NOTE = "Payment failed because the provider checkout window expired.";

    private final PaymentTransactionRepository transactionRepository;

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void failExpiredOnlineTransactions() {
        LocalDateTime now = LocalDateTime.now();
        int failedCount = transactionRepository.failExpiredOnlineTransactions(
                PaymentStatus.PENDING,
                PaymentStatus.FAILED,
                ONLINE_METHOD_CODES,
                now,
                EXPIRATION_NOTE
        );

        if (failedCount > 0) {
            log.info("Marked {} expired PayOS/SePay transactions as failed.", failedCount);
        }
    }
}
