package com.phungvanlong.trektoeic.webauthn.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime lastUsedAt;
    private long signatureCount;
    private Long teacherId;
    private String teacherName;
    private String teacherEmail;
}
