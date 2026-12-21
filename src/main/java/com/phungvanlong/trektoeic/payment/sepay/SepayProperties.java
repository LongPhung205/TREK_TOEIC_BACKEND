package com.phungvanlong.trektoeic.payment.sepay;

import lombok.*;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;

@Configuration
@ConfigurationProperties(prefix = "sepay")
@Data
public class SepayProperties {

    public static final String SANDBOX_METHOD_CODE = "SEPAY_SANDBOX";
    public static final String PRODUCTION_METHOD_CODE = "SEPAY";

    private String environment = "sandbox";
    private String merchantId;
    private String secretKey;
    private String apiToken;
    private String ipnSecretKey;
    private String checkoutUrl;
    private String apiUrl;
    private String webhookUrl;
    private String returnUrl;
    private String cancelUrl;
    private String orderPrefix = "TOEIC_";
    private int transactionTimeoutMinutes = 15;

    public String paymentMethodCode() {
        return "production".equalsIgnoreCase(environment) ? PRODUCTION_METHOD_CODE : SANDBOX_METHOD_CODE;
    }

    @PostConstruct
    void validateProductionWebhookCredential() {
        if ("production".equalsIgnoreCase(environment) && (apiToken == null || apiToken.isBlank())) {
            throw new IllegalStateException("SEPAY_API_TOKEN must be configured for production");
        }
        if ("production".equalsIgnoreCase(environment) && (ipnSecretKey == null || ipnSecretKey.isBlank())) {
            throw new IllegalStateException("SEPAY_IPN_SECRET_KEY must be configured for production IPN authentication");
        }
    }
}
