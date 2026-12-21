package com.phungvanlong.trektoeic.webauthn.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebAuthnCredentialResponse {

    private Long id;
    private String credentialNickname;
    private String credentialId;
    private String transports;

    @JsonProperty("isActive")
    private boolean isActive;

    @JsonProperty("active")
    public boolean getActive() {
        return isActive;
    }

    private LocalDateTime createdAt;
    private LocalDateTime lastUsedAt;
    private long signatureCount;
    private boolean signatureCounterAnomaly;
    private Long counterExpectedMinimum;
    private Long counterReceived;
    private LocalDateTime counterAnomalyDetectedAt;
    private Long teacherId;
    private String teacherName;
    private String teacherEmail;
}

