package com.phungvanlong.trektoeic.payment.service;

import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.payment.dto.request.InitSepayPaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.request.SepayWebhookPayload;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentReceiptResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface PaymentService {

    SepayInitResponse initSepayCheckout(Long currentUserId, InitSepayPaymentRequest request);

    SepayInitResponse initCashCheckout(Long currentUserId, InitSepayPaymentRequest request);

    PaymentTransactionResponse getTransactionByCode(String transactionCode);

    PaymentTransactionResponse getTransactionByEnrollmentCode(String enrollmentCode);

    PaymentReceiptResponse getReceiptByTransactionCode(String transactionCode);

    Map<String, Object> processSepayWebhook(String authHeader, SepayWebhookPayload payload, String rawPayload);

    PageResponse<PaymentTransactionResponse> getMyPaymentHistory(Long currentUserId, Pageable pageable);

    PageResponse<PaymentTransactionResponse> getAllTransactionsForAdmin(
            PaymentStatus status,
            String methodCode,
            String reconciliationType,
            Pageable pageable
    );

    Map<String, Object> getAdminPaymentStats();

    PaymentTransactionResponse manualConfirmTransaction(Long transactionId, Long adminId, String note);
}
