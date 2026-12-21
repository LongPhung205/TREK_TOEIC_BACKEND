package com.phungvanlong.trektoeic.payment.payos;

import lombok.*;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "payos")
public class PayOSProperties {
    private String clientId;
    private String apiKey;
    private String checksumKey;
    private String apiUrl = "https://api-merchant.payos.vn";
    private String returnUrl = "http://localhost:4200/payment/result";
    private String cancelUrl = "http://localhost:4200/payment/cancel";
    private int transactionTimeoutMinutes = 15;
}
