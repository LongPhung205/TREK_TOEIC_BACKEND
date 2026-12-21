package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomParticipantResponse {
    private Long id;
    private Long userId;
    private String fullName;
    private String avatarUrl;
    private String role;
    private LocalDateTime firstJoinTime;
    private LocalDateTime lastLeaveTime;
    private Integer totalDurationSeconds;
    private String attendanceStatus;
    private String note;
}

