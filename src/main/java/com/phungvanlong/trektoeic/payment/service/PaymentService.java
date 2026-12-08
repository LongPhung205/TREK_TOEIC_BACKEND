package com.phungvanlong.trektoeic.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.payment.dto.request.InitSepayPaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.request.SepayWebhookPayload;
import com.phungvanlong.trektoeic.payment.dto.request.MomoIpnPayload;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentReceiptResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.dto.response.MomoInitResponse;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import org.springframework.data.domain.Pageable;

import java.util.Map;

public interface PaymentService {

    SepayInitResponse initSepayCheckout(Long currentUserId, InitSepayPaymentRequest request);

    MomoInitResponse initMomoCheckout(Long currentUserId, InitSepayPaymentRequest request);

    SepayInitResponse initPayosCheckout(Long currentUserId, InitSepayPaymentRequest request);

    void processPayosWebhook(JsonNode payload);

    SepayInitResponse initCashCheckout(Long currentUserId, InitSepayPaymentRequest request);

    PaymentTransactionResponse getTransactionByCode(String transactionCode);

    PaymentTransactionResponse getTransactionByEnrollmentCode(String enrollmentCode);

    PaymentReceiptResponse getReceiptByTransactionCode(String transactionCode);

    Map<String, Object> processSepayWebhook(String authHeader, SepayWebhookPayload payload, String rawPayload);

    Map<String, Object> processSepayPaymentGatewayIpn(String secretHeader, JsonNode payload);

    void processMomoIpn(MomoIpnPayload payload);

    PaymentTransactionResponse reconcileMomoTransaction(Long transactionId);

    PageResponse<PaymentTransactionResponse> getMyPaymentHistory(Long currentUserId, Pageable pageable);

    PageResponse<PaymentTransactionResponse> getAllTransactionsForAdmin(
            PaymentStatus status,
            String methodCode,
            String reconciliationType,
            Pageable pageable
    );

    Map<String, Object> getAdminPaymentStats();

    PaymentTransactionResponse manualConfirmTransaction(Long transactionId, Long adminId, String note);

    PaymentTransactionResponse cancelCashTransactionNotReceived(Long transactionId, Long adminId);

    PaymentTransactionResponse cancelUnpaidMomoTransaction(Long transactionId, Long adminId);
}
