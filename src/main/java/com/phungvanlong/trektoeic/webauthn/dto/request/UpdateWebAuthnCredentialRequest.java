package com.phungvanlong.trektoeic.webauthn.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateWebAuthnCredentialRequest {

    @Size(max = 100, message = "{validation.size_max}")
    private String credentialNickname;

    private Boolean isActive;
}
