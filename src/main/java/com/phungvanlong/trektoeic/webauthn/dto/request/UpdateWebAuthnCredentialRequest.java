package com.phungvanlong.trektoeic.webauthn.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateWebAuthnCredentialRequest {

    @Size(max = 100, message = "{validation.size_max}")
    private String credentialNickname;

    private Boolean isActive;
}
