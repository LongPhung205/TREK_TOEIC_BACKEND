package com.phungvanlong.trektoeic.auth.dto.request;

import lombok.*;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class GoogleLinkVerificationRequest {
    @NotBlank private String challengeId;
    @NotBlank private String otp;
    private boolean rememberMe;
}
