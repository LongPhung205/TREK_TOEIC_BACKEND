package com.phungvanlong.trektoeic.webauthn.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinishRegistrationRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String credentialNickname;

    @NotBlank(message = "{validation.not_blank}")
    private String credentialJson;
}
