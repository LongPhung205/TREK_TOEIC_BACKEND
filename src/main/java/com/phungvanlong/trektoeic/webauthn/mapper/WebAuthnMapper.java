package com.phungvanlong.trektoeic.webauthn.mapper;

import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import org.springframework.stereotype.Component;

import java.util.Base64;

/**
 * Mapper for WebAuthn credential entities and response DTOs.
 */
@Component
public class WebAuthnMapper {

    public WebAuthnCredentialResponse toCredentialResponse(WebAuthnCredential c) {
        if (c == null) {
            return null;
        }

        String base64Id = c.getCredentialId() != null
                ? Base64.getUrlEncoder().withoutPadding().encodeToString(c.getCredentialId())
                : null;

        String teacherName = null;
        String teacherEmail = null;
        Long teacherId = null;

        if (c.getUser() != null) {
            teacherId = c.getUser().getId();
            teacherEmail = c.getUser().getEmail();
            teacherName = (c.getUser().getUserProfile() != null && c.getUser().getUserProfile().getFullName() != null)
                    ? c.getUser().getUserProfile().getFullName()
                    : c.getUser().getEmail();
        }

        return WebAuthnCredentialResponse.builder()
                .id(c.getId())
                .credentialNickname(c.getCredentialNickname())
                .credentialId(base64Id)
                .transports(c.getTransports())
                .isActive(c.isActive())
                .createdAt(c.getCreatedAt())
                .lastUsedAt(c.getLastUsedAt())
                .signatureCount(c.getSignatureCount())
                .signatureCounterAnomaly(c.isSignatureCounterAnomaly())
                .counterExpectedMinimum(c.getCounterExpectedMinimum())
                .counterReceived(c.getCounterReceived())
                .counterAnomalyDetectedAt(c.getCounterAnomalyDetectedAt())
                .teacherId(teacherId)
                .teacherName(teacherName)
                .teacherEmail(teacherEmail)
                .build();
    }
}
