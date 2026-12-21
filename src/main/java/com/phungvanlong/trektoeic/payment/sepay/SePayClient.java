package com.phungvanlong.trektoeic.payment.sepay;

import lombok.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class SePayClient {
    private final SepayProperties properties;

    public String requestDirectCheckoutUrl(Map<String, String> signedParams, String signature) {
        try {
            String initUrl = properties.getCheckoutUrl();
            if (initUrl == null || initUrl.isBlank()) initUrl = "https://pay-sandbox.sepay.vn/v1/checkout/init";
            else if (!initUrl.endsWith("/init")) initUrl += "/init";
            Map<String, String> bodyParams = new LinkedHashMap<>(signedParams);
            bodyParams.put("signature", signature);
            String formBody = bodyParams.entrySet().stream()
                    .map(entry -> URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8) + "="
                            + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));
            HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                    .connectTimeout(Duration.ofSeconds(5)).build();
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(initUrl))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 302 || response.statusCode() == 301) {
                Optional<String> location = response.headers().firstValue("Location");
                if (location.isPresent() && !location.get().isBlank()) return location.get();
            } else {
                log.warn("SePay Sandbox /init returned status code: {}, body: {}", response.statusCode(), response.body());
            }
        } catch (Exception ex) {
            log.warn("Could not retrieve direct redirect from SePay /init, fallback to parameterized URL: {}", ex.getMessage());
        }
        return null;
    }
}
