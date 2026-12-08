package com.phungvanlong.trektoeic.payment.momo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.payment.dto.PaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentResponse;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;
import com.phungvanlong.trektoeic.payment.dto.request.MomoIpnPayload;
import com.phungvanlong.trektoeic.payment.gateway.PaymentWebhookGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MomoPaymentGateway implements PaymentWebhookGateway {
    private final MomoProperties properties;
    private final MomoClient client;
    private final MomoSignature signature;
    private final ObjectMapper objectMapper;

    @Override
    public String methodCode() {
        return "MOMO_SANDBOX";
    }

    @Override
    public PaymentResponse createPayment(PaymentRequest request) throws IOException, InterruptedException {
        Map<String, Object> data = request.providerData();
        String operation = (String) data.get("operation");
        String transactionCode = (String) data.get("transactionCode");
        String requestId = (String) data.get("requestId");
        String endpoint;
        Map<String, Object> body;
        if ("QUERY".equals(operation)) {
            endpoint = properties.getQueryUrl();
            body = buildQueryRequest(transactionCode, requestId);
        } else {
            endpoint = properties.getCreateUrl();
            body = buildCreateRequest(transactionCode, requestId,
                    ((Number) data.get("amount")).longValue(), (String) data.get("enrollmentCode"));
        }
        return PaymentResponse.providerBody(200, client.sendRequest(endpoint, body));
    }

    private Map<String, Object> buildCreateRequest(String transactionCode, String requestId, long amount,
                                                   String enrollmentCode) {
        String orderInfo = "Thanh toán học phí " + enrollmentCode;
        String redirectUrl = UriComponentsBuilder.fromUriString(properties.getRedirectUrl())
                .queryParam("txn", transactionCode).build().encode().toUriString();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", properties.getPartnerCode());
        body.put("requestId", requestId);
        body.put("orderId", transactionCode);
        body.put("amount", amount);
        body.put("orderInfo", orderInfo);
        body.put("redirectUrl", redirectUrl);
        body.put("ipnUrl", properties.getIpnUrl());
        body.put("requestType", properties.getRequestType());
        body.put("extraData", "");
        body.put("lang", "vi");
        body.put("signature", signature.sign(String.join("&",
                "accessKey=" + properties.getAccessKey(), "amount=" + amount, "extraData=",
                "ipnUrl=" + properties.getIpnUrl(), "orderId=" + transactionCode,
                "orderInfo=" + orderInfo, "partnerCode=" + properties.getPartnerCode(),
                "redirectUrl=" + redirectUrl, "requestId=" + requestId,
                "requestType=" + properties.getRequestType())));
        return body;
    }

    private Map<String, Object> buildQueryRequest(String transactionCode, String requestId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("partnerCode", properties.getPartnerCode());
        body.put("requestId", requestId);
        body.put("orderId", transactionCode);
        body.put("lang", "vi");
        body.put("signature", signature.sign("accessKey=" + properties.getAccessKey()
                + "&orderId=" + transactionCode + "&partnerCode=" + properties.getPartnerCode()
                + "&requestId=" + requestId));
        return body;
    }

    public void validateCredentials() {
        signature.validateCredentials();
    }

    public String sign(String canonical) {
        return signature.sign(canonical);
    }

    public boolean verifyCreateResponse(JsonNode body) {
        return signature.verifyCreateResponse(body);
    }

    public boolean verifyIpnSignature(MomoIpnPayload payload) {
        return signature.verifyIpnSignature(payload);
    }

    @Override
    public PaymentWebhookResult verifyWebhook(PaymentWebhookRequest request) {
        try {
            MomoIpnPayload payload = objectMapper.treeToValue(request.payload(), MomoIpnPayload.class);
            boolean valid = signature.verifyIpnSignature(payload)
                    && properties.getPartnerCode().equals(payload.getPartnerCode());
            String eventId = (payload.getRequestId() == null ? "" : payload.getRequestId()) + "_"
                    + (payload.getTransId() == null ? "unknown" : payload.getTransId());
            BigDecimal amount = payload.getAmount() == null ? null : BigDecimal.valueOf(payload.getAmount());
            return new PaymentWebhookResult(valid, eventId, payload.getOrderId(), amount,
                    payload.getTransId() == null ? null : payload.getTransId().toString(),
                    valid && payload.getResultCode() != null && payload.getResultCode() == 0, request.payload());
        } catch (Exception ex) {
            return new PaymentWebhookResult(false, null, null, null, null, false, request.payload());
        }
    }
}
