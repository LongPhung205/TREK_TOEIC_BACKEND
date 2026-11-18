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

    @NotBlank(message = "Tên thiết bị không được để trống")
    private String credentialNickname;

    @NotBlank(message = "Dữ liệu xác thực credentialJson không được để trống")
    private String credentialJson;
}
