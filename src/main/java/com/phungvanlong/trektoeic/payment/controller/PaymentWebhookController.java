package com.phungvanlong.trektoeic.payment.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.payment.dto.request.MomoIpnPayload;
import com.phungvanlong.trektoeic.payment.dto.request.SepayWebhookPayload;
import com.phungvanlong.trektoeic.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping({"/payment", "/api/v1/payment"})
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payment Webhooks", description = "Payment gateway callbacks")
public class PaymentWebhookController {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    @PostMapping("/sepay/webhook")
    @Operation(summary = "SePay payment notification")
    public ResponseEntity<Map<String, Object>> handleSepayWebhook(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestHeader(value = "X-Secret-Key", required = false) String secretHeader,
            @RequestBody String rawPayload) {
        JsonNode payload = parsePayload(rawPayload);
        if (payload != null && payload.hasNonNull("notification_type")) {
            log.info("Received SePay Payment Gateway IPN: notificationType={}, invoice={}, amount={}",
                    payload.path("notification_type").asText(),
                    payload.path("order").path("order_invoice_number").asText(),
                    payload.path("order").path("order_amount").asText());
            return ResponseEntity.ok(paymentService.processSepayPaymentGatewayIpn(secretHeader, payload));
        }

        SepayWebhookPayload legacyPayload = objectMapper.convertValue(payload, SepayWebhookPayload.class);
        log.info("Received SePay IPN webhook: id={}, orderCode={}, content={}, amount={}",
                legacyPayload.getId(), legacyPayload.getOrderCode(), legacyPayload.getContent(), legacyPayload.getTransferAmount());
        return ResponseEntity.ok(paymentService.processSepayWebhook(authHeader, legacyPayload, rawPayload));
    }

    @PostMapping("/momo/ipn")
    @Operation(summary = "MoMo Sandbox IPN")
    public ResponseEntity<Void> handleMomoIpn(@RequestBody MomoIpnPayload payload) {
        paymentService.processMomoIpn(payload);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping("/payos/webhook")
    @Operation(summary = "PayOS payment webhook")
    public ResponseEntity<Void> handlePayosWebhook(@RequestBody String rawPayload) {
        JsonNode payload = parsePayload(rawPayload);
        paymentService.processPayosWebhook(payload);
        return ResponseEntity.noContent().build();
    }

    private JsonNode parsePayload(String rawPayload) {
        try {
            JsonNode payload = objectMapper.readTree(rawPayload);
            if (payload == null || !payload.isObject()) {
                throw new AppException(ErrorCode.VALIDATION_FAILED, "Webhook payload must be a JSON object");
            }
            return payload;
        } catch (JsonProcessingException ex) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Invalid webhook JSON payload");
        }
    }
}
