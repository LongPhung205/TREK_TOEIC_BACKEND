package com.phungvanlong.trektoeic.live.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LiveTokenResponse {
    private String token;
    private String livekitUrl;
    private String roomName;
    private Boolean isHost;
    private String participantIdentity;
    private String participantName;
}

