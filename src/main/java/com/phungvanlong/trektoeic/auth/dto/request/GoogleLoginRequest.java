package com.phungvanlong.trektoeic.auth.dto.request;

import lombok.*;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class GoogleLoginRequest {
    @NotBlank
    private String credential;
    private boolean rememberMe;
}
