package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import io.livekit.server.WebhookReceiver;
import livekit.LivekitWebhook;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveWebhookService {

    private final WebhookReceiver webhookReceiver;
    private final LiveRoomRepository liveRoomRepository;
    private final RoomParticipantRepository participantRepository;
    private final LiveAttendanceService liveAttendanceService;
    private final RedisTemplate<String, Object> redisTemplate;

    public void processWebhook(String body, String authHeader) {
        LivekitWebhook.WebhookEvent event = webhookReceiver.receive(body, authHeader);
        handleEvent(event);
    }

    @Transactional
    public void handleEvent(LivekitWebhook.WebhookEvent event) {
        String eventType = event.getEvent();
        log.info("Received LiveKit Webhook event: {}", eventType);

        switch (eventType) {
            case "participant_joined" -> handleParticipantJoined(event);
            case "participant_left" -> handleParticipantLeft(event);
            case "room_finished" -> handleRoomFinished(event);
            default -> log.debug("Unhandled LiveKit Webhook event: {}", eventType);
        }
    }

    public void handleParticipantJoined(LivekitWebhook.WebhookEvent event) {
        if (!event.hasParticipant() || !event.hasRoom()) return;

        String identity = event.getParticipant().getIdentity();
        String participantSid = event.getParticipant().getSid();
        String roomName = event.getRoom().getName();

        Long userId;
        try {
            userId = Long.parseLong(identity);
        } catch (NumberFormatException e) {
            log.warn("Invalid participant identity: {}", identity);
            return;
        }

        LiveRoom room = liveRoomRepository.findByLivekitRoomName(roomName).orElse(null);
        if (room == null) {
            log.warn("Live room not found for room name: {}", roomName);
            return;
        }
        if (participantSid.isBlank()) {
            log.warn("Participant SID missing for join event in room {} and user {}", roomName, userId);
            return;
        }

        String redisKey = connectedAtKey(room.getId(), userId, participantSid);
        redisTemplate.opsForValue().set(redisKey, String.valueOf(System.currentTimeMillis()), Duration.ofHours(6));

        String role = room.getHostUserId().equals(userId) ? "HOST" : "STUDENT";
        if (!participantRepository.existsByRoomIdAndUserId(room.getId(), userId)) {
            participantRepository.save(RoomParticipant.builder()
                    .roomId(room.getId())
                    .userId(userId)
                    .role(role)
                    .firstJoinTime(LocalDateTime.now())
                    .attendanceStatus("PRESENT")
                    .build());
            log.info("Participant {} joined room {} for the first time as {}", userId, room.getId(), role);
        } else {
            log.info("Participant {} reconnected to room {}", userId, room.getId());
        }
        if ("STUDENT".equals(role)) {
            liveAttendanceService.recordStudentJoin(room, userId);
        }
    }

    public void handleParticipantLeft(LivekitWebhook.WebhookEvent event) {
        if (!event.hasParticipant() || !event.hasRoom()) return;

        String identity = event.getParticipant().getIdentity();
        String participantSid = event.getParticipant().getSid();
        String roomName = event.getRoom().getName();

        Long userId;
        try {
            userId = Long.parseLong(identity);
        } catch (NumberFormatException e) {
            log.warn("Invalid participant identity: {}", identity);
            return;
        }

        LiveRoom room = liveRoomRepository.findByLivekitRoomName(roomName).orElse(null);
        if (room == null) return;
        if (participantSid.isBlank()) {
            log.warn("Participant SID missing for leave event in room {} and user {}", roomName, userId);
            return;
        }

        String redisKey = connectedAtKey(room.getId(), userId, participantSid);
        Object connectedAtVal = redisTemplate.opsForValue().get(redisKey);
        if (connectedAtVal != null) {
            try {
                long connectedAtMs = Long.parseLong(connectedAtVal.toString());
                int deltaSec = (int) Math.max(0, (System.currentTimeMillis() - connectedAtMs) / 1000);
                participantRepository.addDurationAndUpdateLeaveTime(room.getId(), userId, deltaSec, LocalDateTime.now());
                redisTemplate.delete(redisKey);
                log.info("Participant {} left room {}. Added {} seconds.", userId, room.getId(), deltaSec);
            } catch (Exception e) {
                log.error("Failed to update participant left duration: {}", e.getMessage());
            }
        }
    }

    private String connectedAtKey(Long roomId, Long userId, String participantSid) {
        return "livekit:session:" + roomId + ":user:" + userId + ":participant:" + participantSid + ":connected_at";
    }

    public void handleRoomFinished(LivekitWebhook.WebhookEvent event) {
        if (!event.hasRoom()) return;
        String roomName = event.getRoom().getName();

        LiveRoom room = liveRoomRepository.findByLivekitRoomName(roomName).orElse(null);
        if (room == null) return;

        room.setClosedAt(LocalDateTime.now());
        liveRoomRepository.save(room);

        log.info("Room {} (id: {}) finished. Finalizing attendance...", roomName, room.getId());
        liveAttendanceService.finalizeRoomAttendance(room);
    }
}

