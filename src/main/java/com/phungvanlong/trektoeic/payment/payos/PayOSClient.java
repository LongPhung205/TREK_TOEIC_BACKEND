package com.phungvanlong.trektoeic.payment.payos;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class PayOSClient {
    private final PayOSProperties properties;
    private final ObjectMapper objectMapper;

    public CheckoutResult createPaymentLink(Map<String, Object> requestData) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getApiUrl() + "/v2/payment-requests"))
                .timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json")
                .header("x-client-id", properties.getClientId()).header("x-api-key", properties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestData), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new CheckoutResult(response.statusCode(), objectMapper.readTree(response.body()));
    }

    public record CheckoutResult(int statusCode, JsonNode body) { }
}
