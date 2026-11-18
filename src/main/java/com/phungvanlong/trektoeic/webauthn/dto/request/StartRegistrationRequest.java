package com.phungvanlong.trektoeic.webauthn.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StartRegistrationRequest {

    @NotBlank(message = "Tên thiết bị không được để trống")
    @Size(min = 3, max = 100, message = "Tên thiết bị phải từ 3 đến 100 ký tự")
    private String credentialNickname;
}
