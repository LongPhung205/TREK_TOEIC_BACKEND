package com.phungvanlong.trektoeic.live.service;

import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.live.dto.request.SendChatMessageRequest;
import com.phungvanlong.trektoeic.live.dto.response.ChatMessageResponse;
import com.phungvanlong.trektoeic.live.dto.response.LiveRoomStateResponse;
import com.phungvanlong.trektoeic.live.dto.response.RoomParticipantResponse;
import com.phungvanlong.trektoeic.live.dto.response.WhiteboardStateResponse;
import com.phungvanlong.trektoeic.live.entity.LiveRoom;
import com.phungvanlong.trektoeic.live.entity.RoomChatMessage;
import com.phungvanlong.trektoeic.live.entity.RoomParticipant;
import com.phungvanlong.trektoeic.live.repository.LiveRoomRepository;
import com.phungvanlong.trektoeic.live.repository.RoomChatMessageRepository;
import com.phungvanlong.trektoeic.live.repository.RoomParticipantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LiveRoomService {

    private final LiveRoomRepository liveRoomRepository;
    private final RoomParticipantRepository participantRepository;
    private final RoomChatMessageRepository chatMessageRepository;
    private final UserProfileRepository userProfileRepository;
    private final LiveWhiteboardService whiteboardService;

    @Transactional(readOnly = true)
    public LiveRoomStateResponse getRoomState(Long roomId) {
        LiveRoom room = liveRoomRepository.findById(roomId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));

        List<RoomParticipant> participants = participantRepository.findByRoomId(roomId);
        List<Long> userIds = participants.stream().map(RoomParticipant::getUserId).toList();

        Map<Long, UserProfile> profileMap = userProfileRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserProfile::getAccountId, p -> p));

        String hostName = userProfileRepository.findById(room.getHostUserId())
                .map(UserProfile::getFullName)
                .orElse("Host");

        List<RoomParticipantResponse> participantResponses = participants.stream().map(p -> {
            UserProfile up = profileMap.get(p.getUserId());
            return RoomParticipantResponse.builder()
                    .id(p.getId())
                    .userId(p.getUserId())
                    .fullName(up != null ? up.getFullName() : "User " + p.getUserId())
                    .avatarUrl(up != null ? up.getAvatarUrl() : null)
                    .role(p.getRole())
                    .firstJoinTime(p.getFirstJoinTime())
                    .lastLeaveTime(p.getLastLeaveTime())
                    .totalDurationSeconds(p.getTotalDurationSeconds())
                    .attendanceStatus(p.getAttendanceStatus())
                    .note(p.getNote())
                    .build();
        }).toList();

        return LiveRoomStateResponse.builder()
                .id(room.getId())
                .sessionId(room.getSessionId())
                .livekitRoomName(room.getLivekitRoomName())
                .hostUserId(room.getHostUserId())
                .hostName(hostName)
                .isLocked(room.getIsLocked())
                .isRecording(room.getIsRecording())
                .activeFeature(room.getActiveFeature())
                .participants(participantResponses)
                .build();
    }

    @Transactional(readOnly = true)
    public LiveRoomStateResponse getRoomStateBySessionId(Long sessionId) {
        LiveRoom room = liveRoomRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new AppException(ErrorCode.LIVE_ROOM_NOT_FOUND));
        return getRoomState(room.getId());
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getChatMessages(Long roomId) {
        return chatMessageRepository.findByRoomIdOrderBySentAtAsc(roomId).stream()
                .map(m -> ChatMessageResponse.builder()
                        .id(m.getId())
                        .roomId(m.getRoomId())
                        .senderId(m.getSenderId())
                        .senderName(m.getSenderName())
                        .messageType(m.getMessageType())
                        .content(m.getContent())
                        .attachmentUrl(m.getAttachmentUrl())
                        .sentAt(m.getSentAt())
                        .build())
                .toList();
    }

    @Transactional
    public ChatMessageResponse sendChatMessage(Long roomId, Long senderId, SendChatMessageRequest request) {
        String senderName = userProfileRepository.findById(senderId)
                .map(UserProfile::getFullName)
                .orElse("User " + senderId);

        RoomChatMessage msg = RoomChatMessage.builder()
                .roomId(roomId)
                .senderId(senderId)
                .senderName(senderName)
                .messageType(request.getMessageType() != null ? request.getMessageType() : "TEXT")
                .content(request.getContent())
                .attachmentUrl(request.getAttachmentUrl())
                .build();

        RoomChatMessage saved = chatMessageRepository.save(msg);
        return ChatMessageResponse.builder()
                .id(saved.getId())
                .roomId(saved.getRoomId())
                .senderId(saved.getSenderId())
                .senderName(saved.getSenderName())
                .messageType(saved.getMessageType())
                .content(saved.getContent())
                .attachmentUrl(saved.getAttachmentUrl())
                .sentAt(saved.getSentAt())
                .build();
    }

    public WhiteboardStateResponse getWhiteboardState(Long roomId) {
        List<String> strokes = whiteboardService.getStrokes(roomId);
        return WhiteboardStateResponse.builder()
                .roomId(roomId)
                .strokes(strokes)
                .build();
    }

    public void saveWhiteboardStroke(Long roomId, String strokeJson) {
        whiteboardService.saveStroke(roomId, strokeJson);
    }

    public void clearWhiteboard(Long roomId) {
        whiteboardService.clearWhiteboard(roomId);
    }
}

