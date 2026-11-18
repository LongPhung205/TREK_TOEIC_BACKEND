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

    @Size(max = 100, message = "Tên thiết bị không được vượt quá 100 ký tự")
    private String credentialNickname;

    private Boolean isActive;
}
