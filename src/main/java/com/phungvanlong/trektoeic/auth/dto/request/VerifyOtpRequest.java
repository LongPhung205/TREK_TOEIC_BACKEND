package com.phungvanlong.trektoeic.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerifyOtpRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Email(message = "{validation.invalid_email}")
    private String email;

    @NotBlank(message = "{validation.not_blank}")
    @Pattern(regexp = "^\\d{6}$", message = "{validation.otp_format}")
    private String otp;
}

