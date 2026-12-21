package com.phungvanlong.trektoeic.webauthn.mapper;

import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Base64;

@Mapper(componentModel = "spring")
public interface WebAuthnMapper {

    @Mapping(target = "credentialId", expression = "java(toUrlSafeBase64(c.getCredentialId()))")
    @Mapping(target = "teacherId", source = "user.id")
    @Mapping(target = "teacherName", expression = "java(resolveTeacherName(c))")
    @Mapping(target = "teacherEmail", source = "user.email")
    WebAuthnCredentialResponse toCredentialResponse(WebAuthnCredential c);

    default String toUrlSafeBase64(byte[] credentialId) {
        return credentialId == null ? null : Base64.getUrlEncoder().withoutPadding().encodeToString(credentialId);
    }

    default String resolveTeacherName(WebAuthnCredential credential) {
        if (credential == null || credential.getUser() == null) return null;
        var user = credential.getUser();
        return user.getUserProfile() != null && user.getUserProfile().getFullName() != null
                ? user.getUserProfile().getFullName()
                : user.getEmail();
    }
}
