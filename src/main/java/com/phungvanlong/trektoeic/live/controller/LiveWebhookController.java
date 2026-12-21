package com.phungvanlong.trektoeic.live.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.live.service.LiveWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;

@Slf4j
@RestController
@RequestMapping("/live")
@RequiredArgsConstructor
@Tag(name = "LiveKit Virtual Classroom", description = "Các API Webhook nhận sự kiện từ LiveKit Server")
public class LiveWebhookController {

    private final LiveWebhookService liveWebhookService;

    @PostMapping("/webhook")
    @Operation(summary = "Nhận sự kiện Webhook từ LiveKit Server")
    public ResponseEntity<String> receiveWebhook(
            @RequestBody String body,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            liveWebhookService.processWebhook(body, authHeader);
            return ResponseEntity.ok("ok");
        } catch (Exception e) {
            log.error("Error processing LiveKit webhook: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body("invalid webhook");
        }
    }
}

