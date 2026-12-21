package com.phungvanlong.trektoeic.webauthn.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebAuthnAssertionResult {

    private Long credentialDbId;
    private byte[] credentialId;
    private boolean userVerified;
    private long signatureCount;
    private String username;
}
