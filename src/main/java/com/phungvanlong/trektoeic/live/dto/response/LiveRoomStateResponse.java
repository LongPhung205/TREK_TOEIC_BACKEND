package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveRoomStateResponse {
    private Long id;
    private Long sessionId;
    private String livekitRoomName;
    private Long hostUserId;
    private String hostName;
    private Boolean isLocked;
    private Boolean isRecording;
    private String activeFeature;
    private List<RoomParticipantResponse> participants;
}

