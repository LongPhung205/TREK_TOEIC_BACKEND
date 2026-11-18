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
public class FinishAssertionRequest {

    @NotBlank(message = "Dữ liệu assertion credentialJson không được để trống")
    private String credentialJson;
}
