package com.phungvanlong.trektoeic.live.config;

import lombok.*;
import lombok.RequiredArgsConstructor;
import io.livekit.server.RoomServiceClient;
import io.livekit.server.WebhookReceiver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class LiveKitBeans {

    private final LiveKitConfig liveKitConfig;

    @Bean
    @SuppressWarnings("deprecation")
    public RoomServiceClient roomServiceClient() {
        String httpUrl = liveKitConfig.getUrl()
                .replaceFirst("^ws://", "http://")
                .replaceFirst("^wss://", "https://");
        return RoomServiceClient.create(httpUrl, liveKitConfig.getApiKey(), liveKitConfig.getApiSecret());
    }

    @Bean
    public WebhookReceiver webhookReceiver() {
        return new WebhookReceiver(liveKitConfig.getApiKey(), liveKitConfig.getApiSecret());
    }
}

