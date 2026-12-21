package com.phungvanlong.trektoeic.payment.sepay;

import lombok.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class SePaySignature {
    private static final List<String> SIGNED_FIELD_ORDER = List.of(
            "operation", "payment_method", "order_invoice_number", "order_amount", "currency",
            "order_description", "customer_id", "agreement_id", "agreement_name", "agreement_type",
            "agreement_payment_frequency", "agreement_amount_per_payment", "success_url", "error_url",
            "cancel_url", "merchant", "order_id");

    private final SepayProperties properties;

    public String generate(Map<String, String> params) {
        String secretKey = properties.getSecretKey();
        if (secretKey == null || secretKey.isBlank()) return "";
        List<String> signedParts = new ArrayList<>();
        for (String field : SIGNED_FIELD_ORDER) {
            String value = params.get(field);
            if (value != null) signedParts.add(field + "=" + value);
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(String.join(",", signedParts).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            log.error("Failed to generate SePay signature", ex);
            return "";
        }
    }
}
