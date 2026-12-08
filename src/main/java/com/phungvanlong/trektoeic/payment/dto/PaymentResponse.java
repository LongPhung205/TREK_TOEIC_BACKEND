package com.phungvanlong.trektoeic.payment.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record PaymentResponse(int httpStatus, JsonNode providerBody, String checkoutUrl, String gatewayTransactionId) {
    public static PaymentResponse checkoutUrl(String checkoutUrl) {
        return new PaymentResponse(200, null, checkoutUrl, null);
    }

    public static PaymentResponse providerBody(int httpStatus, JsonNode providerBody) {
        return new PaymentResponse(httpStatus, providerBody, null, null);
    }
}
