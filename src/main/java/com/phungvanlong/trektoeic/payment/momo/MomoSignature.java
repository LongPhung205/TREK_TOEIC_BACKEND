package com.phungvanlong.trektoeic.payment.momo;

import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.payment.dto.request.MomoIpnPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
@RequiredArgsConstructor
public class MomoSignature {
    private final MomoProperties properties;

    public void validateCredentials() {
        if (isBlank(properties.getPartnerCode()) || isBlank(properties.getAccessKey())
                || isBlank(properties.getSecretKey()) || isBlank(properties.getIpnUrl())
                || isBlank(properties.getCreateUrl()) || isBlank(properties.getQueryUrl())) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "MoMo Sandbox chưa được cấu hình đầy đủ ở backend");
        }
        if (!"https".equalsIgnoreCase(URI.create(properties.getIpnUrl()).getScheme())) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "MoMo IPN phải dùng URL HTTPS công khai");
        }
    }

    public String sign(String canonical) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getSecretKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign MoMo request", ex);
        }
    }

    public boolean verifyCreateResponse(JsonNode node) {
        String canonical = "accessKey=" + properties.getAccessKey()
                + "&amount=" + text(node, "amount") + "&message=" + text(node, "message")
                + "&orderId=" + text(node, "orderId") + "&payUrl=" + text(node, "payUrl")
                + "&partnerCode=" + text(node, "partnerCode") + "&requestId=" + text(node, "requestId")
                + "&responseTime=" + text(node, "responseTime") + "&resultCode=" + text(node, "resultCode");
        return verify(canonical, text(node, "signature"));
    }

    public boolean verifyIpnSignature(MomoIpnPayload payload) {
        String canonical = "accessKey=" + properties.getAccessKey()
                + "&amount=" + payload.getAmount()
                + "&extraData=" + nullToEmpty(payload.getExtraData())
                + "&message=" + nullToEmpty(payload.getMessage())
                + "&orderId=" + nullToEmpty(payload.getOrderId())
                + "&orderInfo=" + nullToEmpty(payload.getOrderInfo())
                + "&orderType=" + nullToEmpty(payload.getOrderType())
                + "&partnerCode=" + nullToEmpty(payload.getPartnerCode())
                + "&payType=" + nullToEmpty(payload.getPayType())
                + "&requestId=" + nullToEmpty(payload.getRequestId())
                + "&responseTime=" + payload.getResponseTime()
                + "&resultCode=" + payload.getResultCode()
                + "&transId=" + payload.getTransId();
        return verify(canonical, payload.getSignature());
    }

    private boolean verify(String canonical, String signature) {
        if (signature == null || signature.isBlank()) return false;
        return MessageDigest.isEqual(sign(canonical).getBytes(StandardCharsets.US_ASCII), signature.getBytes(StandardCharsets.US_ASCII));
    }

    private String text(JsonNode node, String field) {
        return node.path(field).isMissingNode() || node.path(field).isNull() ? "" : node.path(field).asText();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
