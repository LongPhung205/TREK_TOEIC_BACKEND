package com.phungvanlong.trektoeic.classroom.service.impl;

import lombok.*;
import com.phungvanlong.trektoeic.classroom.dto.response.PublicIpResponse;
import com.phungvanlong.trektoeic.classroom.service.PublicIpService;
import com.phungvanlong.trektoeic.common.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Slf4j
@Service
public class PublicIpServiceImpl implements PublicIpService {

    private static final List<String> ECHO_SERVICES = List.of(
            "https://api.ipify.org",
            "https://checkip.amazonaws.com",
            "https://icanhazip.com"
    );

    private final HttpClient httpClient;

    public PublicIpServiceImpl() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public PublicIpServiceImpl(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public PublicIpResponse resolvePublicIp(HttpServletRequest request) {
        String clientIp = IpUtils.getClientIp(request);
        boolean isClientPublic = !IpUtils.isPrivateOrLoopbackIp(clientIp);

        log.debug("Resolving IP: clientIp={}, isClientPublic={}", clientIp, isClientPublic);

        String echoIp = fetchPublicIpFromEchoServices();

        if (isClientPublic) {
            log.info("Client IP is a public WAN address: {}", clientIp);
            return PublicIpResponse.builder()
                    .ip(clientIp)
                    .clientIp(clientIp)
                    .echoIp(echoIp)
                    .isPublic(true)
                    .source("CLIENT_REQUEST")
                    .build();
        }

        if (echoIp != null && !echoIp.isBlank()) {
            log.info("Resolved public IP via Echo Service: {}", echoIp);
            return PublicIpResponse.builder()
                    .ip(echoIp)
                    .clientIp(clientIp)
                    .echoIp(echoIp)
                    .isPublic(true)
                    .source("ECHO_SERVICE")
                    .build();
        }

        log.warn("Unable to resolve public IP from echo services. Falling back to local client IP: {}", clientIp);
        return PublicIpResponse.builder()
                .ip(clientIp)
                .clientIp(clientIp)
                .echoIp(null)
                .isPublic(false)
                .source("FALLBACK_LOCAL")
                .build();
    }

    public String fetchPublicIpFromEchoServices() {
        for (String echoUrl : ECHO_SERVICES) {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(echoUrl))
                        .timeout(Duration.ofSeconds(3))
                        .header("User-Agent", "TrekToeic-Server/1.0")
                        .GET()
                        .build();

                HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    String candidate = res.body() != null ? res.body().trim() : "";
                    if (IpUtils.isValidIp(candidate) && !IpUtils.isPrivateOrLoopbackIp(candidate)) {
                        log.debug("Successfully resolved public IP from {}: {}", echoUrl, candidate);
                        return candidate;
                    }
                }
            } catch (Exception e) {
                log.debug("Echo service {} unreachable: {}", echoUrl, e.getMessage());
            }
        }
        return null;
    }
}
