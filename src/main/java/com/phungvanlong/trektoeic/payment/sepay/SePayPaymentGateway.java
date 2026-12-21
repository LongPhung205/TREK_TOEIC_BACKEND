package com.phungvanlong.trektoeic.payment.sepay;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.payment.dto.PaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentResponse;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;
import com.phungvanlong.trektoeic.payment.gateway.PaymentWebhookGateway;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@RequiredArgsConstructor
public class SePayPaymentGateway implements PaymentWebhookGateway {
    private final SepayProperties properties;
    private final SePayClient client;
    private final SePaySignature signature;

    @Override
    public String methodCode() {
        return properties.paymentMethodCode();
    }

    @Override
    public PaymentResponse createPayment(PaymentRequest request) {
        Map<String, Object> data = request.providerData();
        String referenceCode = (String) data.get("referenceCode");
        String transactionCode = (String) data.get("transactionCode");
        String paymentMethod = (String) data.get("paymentMethod");
        BigDecimal amount = (BigDecimal) data.get("amount");
        Map<String, String> signedParams = buildSignedParams(referenceCode, transactionCode, amount, paymentMethod);
        String signatureValue = signature.generate(signedParams);
        String checkoutUrl = client.requestDirectCheckoutUrl(signedParams, signatureValue);
        if (checkoutUrl == null || checkoutUrl.isBlank()) checkoutUrl = buildFallbackCheckoutUrl(signedParams, signatureValue);
        return PaymentResponse.checkoutUrl(checkoutUrl);
    }

    private Map<String, String> buildSignedParams(String referenceCode, String transactionCode,
                                                   BigDecimal amount, String paymentMethod) {
        String successUrl = UriComponentsBuilder.fromUriString(properties.getReturnUrl())
                .queryParam("orderCode", referenceCode).queryParam("txn", transactionCode).build().toUriString();
        String cancelUrl = UriComponentsBuilder.fromUriString(properties.getCancelUrl())
                .queryParam("orderCode", referenceCode).queryParam("txn", transactionCode).build().toUriString();
        Map<String, String> signedParams = new LinkedHashMap<>();
        signedParams.put("operation", "PURCHASE");
        signedParams.put("payment_method", paymentMethod);
        signedParams.put("order_invoice_number", referenceCode);
        signedParams.put("order_amount", String.valueOf(amount.longValue()));
        signedParams.put("currency", "VND");
        signedParams.put("order_description", "Thanh toan hoc phi " + referenceCode);
        signedParams.put("success_url", successUrl);
        signedParams.put("cancel_url", cancelUrl);
        signedParams.put("merchant", properties.getMerchantId());
        return signedParams;
    }

    @Override
    public PaymentWebhookResult verifyWebhook(PaymentWebhookRequest request) {
        validateApiToken(request.authorizationHeader());
        JsonNode payload = request.payload();
        String eventId = payload.path("id").asText(payload.path("referenceCode").asText(""));
        String reference = payload.path("order_code").asText(payload.path("orderCode").asText(null));
        if (reference == null || reference.isBlank()) reference = payload.path("content").asText(null);
        BigDecimal amount = payload.hasNonNull("transferAmount") ? payload.path("transferAmount").decimalValue()
                : payload.hasNonNull("amount") ? payload.path("amount").decimalValue() : null;
        String gatewayTransactionId = payload.path("id").asText(null);
        boolean successful = "in".equalsIgnoreCase(payload.path("transferType").asText())
                || "success".equalsIgnoreCase(payload.path("status").asText());
        return new PaymentWebhookResult(true, eventId, reference, amount, gatewayTransactionId, successful, payload);
    }

    private String buildFallbackCheckoutUrl(Map<String, String> signedParams, String signatureValue) {
        String baseCheckoutUrl = properties.getCheckoutUrl();
        if (baseCheckoutUrl != null && baseCheckoutUrl.endsWith("/init")) {
            baseCheckoutUrl = baseCheckoutUrl.substring(0, baseCheckoutUrl.length() - "/init".length());
        }
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseCheckoutUrl);
        signedParams.forEach(builder::queryParam);
        return builder.queryParam("signature", signatureValue).build().encode(StandardCharsets.UTF_8).toUriString();
    }

    private void validateApiToken(String authHeader) {
        String configuredToken = properties.getApiToken();
        if (configuredToken == null || configuredToken.isBlank() || authHeader == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        int separator = authHeader.indexOf(' ');
        if (separator <= 0 || !"Apikey".equalsIgnoreCase(authHeader.substring(0, separator))) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        String providedToken = authHeader.substring(separator + 1).trim();
        if (providedToken.isEmpty() || !MessageDigest.isEqual(configuredToken.trim().getBytes(StandardCharsets.UTF_8),
                providedToken.getBytes(StandardCharsets.UTF_8))) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }
}
