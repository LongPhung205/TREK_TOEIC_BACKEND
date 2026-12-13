package com.phungvanlong.trektoeic.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GoogleLinkVerificationRequest {
    @NotBlank private String challengeId;
    @NotBlank private String otp;
    private boolean rememberMe;
}
