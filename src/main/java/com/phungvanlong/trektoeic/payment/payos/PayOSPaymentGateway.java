package com.phungvanlong.trektoeic.payment.payos;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.payment.dto.PaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentResponse;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;
import com.phungvanlong.trektoeic.payment.gateway.PaymentWebhookGateway;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PayOSPaymentGateway implements PaymentWebhookGateway {
    private final PayOSProperties properties;
    private final PayOSClient client;
    private final PayOSSignature signature;

    @Override
    public String methodCode() {
        return "PAYOS";
    }

    @Override
    public PaymentResponse createPayment(PaymentRequest request) throws IOException, InterruptedException {
        Map<String, Object> attributes = request.providerData();
        String transactionCode = (String) attributes.get("transactionCode");
        long orderCode = Long.parseLong((String) attributes.get("gatewayRequestId"));
        long amount = ((Number) attributes.get("amount")).longValue();
        String description = "TT" + Long.toString(orderCode).substring(Math.max(0, Long.toString(orderCode).length() - 7));
        String cancelUrl = withTransactionCode(properties.getCancelUrl(), transactionCode);
        String returnUrl = withTransactionCode(properties.getReturnUrl(), transactionCode);
        Map<String, Object> providerData = new LinkedHashMap<>();
        providerData.put("orderCode", orderCode);
        providerData.put("amount", amount);
        providerData.put("description", description);
        providerData.put("cancelUrl", cancelUrl);
        providerData.put("returnUrl", returnUrl);
        providerData.put("expiredAt", attributes.get("expiresAtEpoch"));
        providerData.put("signature", signature.sign("amount=" + amount + "&cancelUrl=" + cancelUrl
                + "&description=" + description + "&orderCode=" + orderCode + "&returnUrl=" + returnUrl));
        PayOSClient.CheckoutResult result = client.createPaymentLink(providerData);
        return PaymentResponse.providerBody(result.statusCode(), result.body());
    }

    public void validateCredentials() {
        signature.validateCredentials();
    }

    public String sign(String canonical) {
        return signature.sign(canonical);
    }

    private String withTransactionCode(String url, String transactionCode) {
        return url + (url.contains("?") ? "&" : "?") + "transactionCode=" + transactionCode;
    }

    public boolean verifyWebhookSignature(JsonNode data, String webhookSignature) {
        return signature.verifyWebhook(data, webhookSignature);
    }

    @Override
    public PaymentWebhookResult verifyWebhook(PaymentWebhookRequest request) {
        JsonNode payload = request.payload();
        JsonNode data = payload == null ? null : payload.path("data");
        String webhookSignature = payload == null ? null : payload.path("signature").asText(null);
        boolean valid = data != null && data.isObject() && webhookSignature != null
                && verifyWebhookSignature(data, webhookSignature);
        BigDecimal amount = data != null && data.hasNonNull("amount") ? data.path("amount").decimalValue() : null;
        String eventId = data == null ? null : data.path("reference").asText(data.path("paymentLinkId").asText(""));
        String reference = data == null ? null : data.path("orderCode").asText(null);
        String transactionId = data == null ? null : data.path("paymentLinkId").asText(null);
        boolean successful = valid && "00".equals(data.path("code").asText()) && payload.path("success").asBoolean(false);
        return new PaymentWebhookResult(valid, eventId, reference, amount, transactionId, successful, payload);
    }
}
