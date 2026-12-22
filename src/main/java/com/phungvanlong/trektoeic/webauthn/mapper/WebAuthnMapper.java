package com.phungvanlong.trektoeic.webauthn.mapper;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import org.springframework.stereotype.Component;

import java.util.Base64;

@Component
public class WebAuthnMapper {

    public WebAuthnCredentialResponse toCredentialResponse(WebAuthnCredential credential) {
        if (credential == null) return null;

        Account teacher = credential.getUser();
        String teacherName = teacher == null ? null
                : teacher.getUserProfile() != null && teacher.getUserProfile().getFullName() != null
                        ? teacher.getUserProfile().getFullName() : teacher.getEmail();

        return WebAuthnCredentialResponse.builder()
                .id(credential.getId())
                .credentialNickname(credential.getCredentialNickname())
                .credentialId(credential.getCredentialId() == null ? null
                        : Base64.getUrlEncoder().withoutPadding().encodeToString(credential.getCredentialId()))
                .transports(credential.getTransports())
                .isActive(credential.isActive())
                .createdAt(credential.getCreatedAt())
                .lastUsedAt(credential.getLastUsedAt())
                .signatureCount(credential.getSignatureCount())
                .signatureCounterAnomaly(credential.isSignatureCounterAnomaly())
                .counterExpectedMinimum(credential.getCounterExpectedMinimum())
                .counterReceived(credential.getCounterReceived())
                .counterAnomalyDetectedAt(credential.getCounterAnomalyDetectedAt())
                .teacherId(teacher == null ? null : teacher.getId())
                .teacherName(teacherName)
                .teacherEmail(teacher == null ? null : teacher.getEmail())
                .build();
    }
}
