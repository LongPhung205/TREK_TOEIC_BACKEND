package com.phungvanlong.trektoeic.payment.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

public record PaymentWebhookResult(
        boolean signatureValid,
        String eventId,
        String reference,
        BigDecimal amount,
        String gatewayTransactionId,
        boolean successful,
        JsonNode providerPayload
) {
}
