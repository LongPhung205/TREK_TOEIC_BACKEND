package com.phungvanlong.trektoeic.payment.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record PaymentWebhookRequest(String authorizationHeader, JsonNode payload) {
}
