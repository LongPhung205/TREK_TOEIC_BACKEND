package com.phungvanlong.trektoeic.payment.momo;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.net.URI;

@Data
@Configuration
@ConfigurationProperties(prefix = "momo")
public class MomoProperties {

    private String environment = "sandbox";
    private String createUrl = "https://test-payment.momo.vn/v2/gateway/api/create";
    private String queryUrl = "https://test-payment.momo.vn/v2/gateway/api/query";
    private String partnerCode;
    private String accessKey;
    private String secretKey;
    private String redirectUrl = "http://localhost:4200/payment/result";
    private String ipnUrl;
    private String requestType = "captureWallet";
    private String orderPrefix = "TTM";
    private int transactionTimeoutMinutes = 15;

    @PostConstruct
    void validateSandboxCredentials() {
        if (!"sandbox".equalsIgnoreCase(environment)) {
            throw new IllegalStateException("MoMo integration is restricted to sandbox until production support is implemented");
        }
        validateSandboxEndpoint(createUrl);
        validateSandboxEndpoint(queryUrl);
    }

    private void validateSandboxEndpoint(String endpoint) {
        URI uri = URI.create(endpoint);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !"test-payment.momo.vn".equalsIgnoreCase(uri.getHost())) {
            throw new IllegalStateException("MoMo API endpoints must use the official HTTPS Sandbox host");
        }
    }
}
