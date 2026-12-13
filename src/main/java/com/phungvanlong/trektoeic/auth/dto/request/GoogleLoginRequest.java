package com.phungvanlong.trektoeic.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GoogleLoginRequest {
    @NotBlank
    private String credential;
    private boolean rememberMe;
}
