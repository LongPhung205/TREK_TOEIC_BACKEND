package com.phungvanlong.trektoeic.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String identifier;

    @NotBlank(message = "{validation.not_blank}")
    private String password;

    @Builder.Default
    private Boolean rememberMe = false;

    public boolean isRememberMe() {
        return Boolean.TRUE.equals(rememberMe);
    }
}

