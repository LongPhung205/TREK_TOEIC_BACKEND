package com.phungvanlong.trektoeic.live.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "livekit")
public class LiveKitConfig {
    private String url = "ws://localhost:7880";
    private String apiUrl = "";
    private String apiKey = "devkey";
    private String apiSecret = "secretkey_livekit_trektoeic_2026";
    private String webhookSecret = "secretkey_livekit_trektoeic_2026";
}

