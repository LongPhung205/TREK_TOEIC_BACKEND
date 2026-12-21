package com.phungvanlong.trektoeic.payment.payos;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PayOSSignature {
    private final PayOSProperties properties;

    public void validateCredentials() {
        if (isBlank(properties.getClientId()) || isBlank(properties.getApiKey()) || isBlank(properties.getChecksumKey())) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "PayOS is not configured. Set PAYOS_CLIENT_ID, PAYOS_API_KEY and PAYOS_CHECKSUM_KEY.");
        }
    }

    public String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getChecksumKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to create PayOS signature", ex);
        }
    }

    public boolean verifyWebhook(JsonNode data, String signature) {
        TreeMap<String, String> values = new TreeMap<>();
        data.fields().forEachRemaining(entry -> values.put(entry.getKey(), canonicalValue(entry.getValue())));
        String canonical = values.entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("&"));
        return MessageDigest.isEqual(sign(canonical).getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
    }

    private String canonicalValue(JsonNode value) {
        if (value == null || value.isNull() || "undefined".equals(value.asText()) || "null".equals(value.asText())) return "";
        if (value.isObject()) {
            TreeMap<String, String> nested = new TreeMap<>();
            value.fields().forEachRemaining(entry -> nested.put(entry.getKey(), canonicalValue(entry.getValue())));
            return nested.toString();
        }
        if (value.isArray()) return value.toString();
        return value.isTextual() ? value.asText() : value.toString();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
