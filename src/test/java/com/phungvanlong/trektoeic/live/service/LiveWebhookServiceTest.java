package com.phungvanlong.trektoeic.live.service;

import static org.mockito.ArgumentMatchers.anyInt;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import io.livekit.server.WebhookReceiver;
import livekit.LivekitModels;
import livekit.LivekitWebhook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import java.time.Duration;

@ExtendWith(MockitoExtension.class)
class LiveWebhookServiceTest {

    @Mock
    private WebhookReceiver webhookReceiver;

    @Mock
    private LiveRoomRepository liveRoomRepository;

    @Mock
    private RoomParticipantRepository participantRepository;

    @Mock
    private LiveAttendanceService liveAttendanceService;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private LiveWebhookService liveWebhookService;

    private LiveRoom mockRoom;

    @BeforeEach
    void setUp() {
        mockRoom = LiveRoom.builder()
                .id(10L)
                .sessionId(1L)
                .livekitRoomName("TOEIC800_K10-SESSION-1")
                .hostUserId(101L)
                .build();
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void handleParticipantJoined_FirstTime_CreatesRecord() {
        LivekitWebhook.WebhookEvent event = LivekitWebhook.WebhookEvent.newBuilder()
                .setEvent("participant_joined")
                .setRoom(LivekitModels.Room.newBuilder().setName("TOEIC800_K10-SESSION-1").build())
                .setParticipant(LivekitModels.ParticipantInfo.newBuilder().setIdentity("201").setSid("PA_old").build())
                .build();

        when(liveRoomRepository.findByLivekitRoomName("TOEIC800_K10-SESSION-1")).thenReturn(Optional.of(mockRoom));
        when(participantRepository.existsByRoomIdAndUserId(10L, 201L)).thenReturn(false);

        liveWebhookService.handleEvent(event);

        verify(participantRepository, times(1)).save(any(RoomParticipant.class));
        verify(liveAttendanceService).recordStudentJoin(mockRoom, 201L);
        verify(valueOperations, times(1)).set(eq("livekit:session:10:user:201:participant:PA_old:connected_at"), any(), any(Duration.class));
    }

    @Test
    void handleParticipantJoined_Reconnect_DoesNotOverwriteFirstJoinTime() {
        LivekitWebhook.WebhookEvent event = LivekitWebhook.WebhookEvent.newBuilder()
                .setEvent("participant_joined")
                .setRoom(LivekitModels.Room.newBuilder().setName("TOEIC800_K10-SESSION-1").build())
                .setParticipant(LivekitModels.ParticipantInfo.newBuilder().setIdentity("201").setSid("PA_reconnect").build())
                .build();

        when(liveRoomRepository.findByLivekitRoomName("TOEIC800_K10-SESSION-1")).thenReturn(Optional.of(mockRoom));
        when(participantRepository.existsByRoomIdAndUserId(10L, 201L)).thenReturn(true);

        liveWebhookService.handleEvent(event);

        verify(participantRepository, never()).save(any(RoomParticipant.class));
        verify(liveAttendanceService).recordStudentJoin(mockRoom, 201L);
        verify(valueOperations, times(1)).set(eq("livekit:session:10:user:201:participant:PA_reconnect:connected_at"), any(), any(Duration.class));
    }

    @Test
    void handleParticipantLeft_AccumulatesDuration() {
        LivekitWebhook.WebhookEvent event = LivekitWebhook.WebhookEvent.newBuilder()
                .setEvent("participant_left")
                .setRoom(LivekitModels.Room.newBuilder().setName("TOEIC800_K10-SESSION-1").build())
                .setParticipant(LivekitModels.ParticipantInfo.newBuilder().setIdentity("201").setSid("PA_left").build())
                .build();

        long tenMinutesAgo = System.currentTimeMillis() - (600 * 1000);
        when(liveRoomRepository.findByLivekitRoomName("TOEIC800_K10-SESSION-1")).thenReturn(Optional.of(mockRoom));
        when(valueOperations.get("livekit:session:10:user:201:participant:PA_left:connected_at")).thenReturn(String.valueOf(tenMinutesAgo));

        liveWebhookService.handleEvent(event);

        verify(participantRepository, times(1)).addDurationAndUpdateLeaveTime(eq(10L), eq(201L), anyInt(), any(LocalDateTime.class));
        verify(redisTemplate, times(1)).delete("livekit:session:10:user:201:participant:PA_left:connected_at");
    }

    @Test
    void handleParticipantLeft_OldDuplicateConnection_DoesNotClearNewConnectionTimestamp() {
        String oldConnectionKey = "livekit:session:10:user:201:participant:PA_old:connected_at";
        String newConnectionKey = "livekit:session:10:user:201:participant:PA_new:connected_at";
        LivekitWebhook.WebhookEvent oldParticipantLeft = LivekitWebhook.WebhookEvent.newBuilder()
                .setEvent("participant_left")
                .setRoom(LivekitModels.Room.newBuilder().setName("TOEIC800_K10-SESSION-1").build())
                .setParticipant(LivekitModels.ParticipantInfo.newBuilder().setIdentity("201").setSid("PA_old").build())
                .build();
        LivekitWebhook.WebhookEvent newParticipantJoined = LivekitWebhook.WebhookEvent.newBuilder()
                .setEvent("participant_joined")
                .setRoom(LivekitModels.Room.newBuilder().setName("TOEIC800_K10-SESSION-1").build())
                .setParticipant(LivekitModels.ParticipantInfo.newBuilder().setIdentity("201").setSid("PA_new").build())
                .build();

        long oldConnectionStartedAt = System.currentTimeMillis() - 600_000;
        when(liveRoomRepository.findByLivekitRoomName("TOEIC800_K10-SESSION-1")).thenReturn(Optional.of(mockRoom));
        when(participantRepository.existsByRoomIdAndUserId(10L, 201L)).thenReturn(true);
        when(valueOperations.get(oldConnectionKey)).thenReturn(String.valueOf(oldConnectionStartedAt));

        liveWebhookService.handleParticipantJoined(newParticipantJoined);
        liveWebhookService.handleParticipantLeft(oldParticipantLeft);

        verify(valueOperations).set(eq(newConnectionKey), any(), any(Duration.class));
        verify(valueOperations).get(oldConnectionKey);
        verify(redisTemplate).delete(oldConnectionKey);
        verify(redisTemplate, never()).delete(newConnectionKey);
        verify(participantRepository).addDurationAndUpdateLeaveTime(eq(10L), eq(201L), anyInt(), any(LocalDateTime.class));
    }

    @Test
    void handleRoomFinished_FinalizesAttendance() {
        LivekitWebhook.WebhookEvent event = LivekitWebhook.WebhookEvent.newBuilder()
                .setEvent("room_finished")
                .setRoom(LivekitModels.Room.newBuilder().setName("TOEIC800_K10-SESSION-1").build())
                .build();

        when(liveRoomRepository.findByLivekitRoomName("TOEIC800_K10-SESSION-1")).thenReturn(Optional.of(mockRoom));

        liveWebhookService.handleEvent(event);

        verify(liveRoomRepository, times(1)).save(mockRoom);
        verify(liveAttendanceService, times(1)).finalizeRoomAttendance(mockRoom);
    }
}
