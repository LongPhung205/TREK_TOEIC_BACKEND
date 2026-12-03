package com.phungvanlong.trektoeic.live.config;

import io.livekit.server.RoomServiceClient;
import io.livekit.server.WebhookReceiver;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class LiveKitBeans {

    private final LiveKitConfig liveKitConfig;

    @Bean
    @SuppressWarnings("deprecation")
    public RoomServiceClient roomServiceClient() {
        String serviceUrl = liveKitConfig.getApiUrl();
        if (serviceUrl == null || serviceUrl.isBlank()) {
            serviceUrl = liveKitConfig.getUrl();
        }
        String httpUrl = serviceUrl
                .replaceFirst("^ws://", "http://")
                .replaceFirst("^wss://", "https://");
        return RoomServiceClient.create(httpUrl, liveKitConfig.getApiKey(), liveKitConfig.getApiSecret());
    }

    @Bean
    public WebhookReceiver webhookReceiver() {
        return new WebhookReceiver(liveKitConfig.getApiKey(), liveKitConfig.getApiSecret());
    }
}

