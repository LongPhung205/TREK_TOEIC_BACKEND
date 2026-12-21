package com.phungvanlong.trektoeic.webauthn.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartRegistrationRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Size(min = 3, max = 100, message = "{validation.size_between}")
    private String credentialNickname;
}
