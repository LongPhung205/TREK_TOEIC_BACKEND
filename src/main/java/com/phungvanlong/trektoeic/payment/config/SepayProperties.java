package com.phungvanlong.trektoeic.payment.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "sepay")
@Data
public class SepayProperties {

    private String environment = "sandbox";
    private String merchantId;
    private String secretKey;
    private String apiToken;
    private String checkoutUrl;
    private String apiUrl;
    private String webhookUrl;
    private String returnUrl;
    private String cancelUrl;
    private String orderPrefix = "TOEIC_";
    private int transactionTimeoutMinutes = 15;
}
