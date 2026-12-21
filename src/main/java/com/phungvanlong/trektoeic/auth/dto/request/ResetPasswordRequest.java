package com.phungvanlong.trektoeic.auth.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String token;

    @NotBlank(message = "{validation.not_blank}")
    @Size(min = 8, max = 50, message = "{validation.size_between}")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$",
            message = "{validation.password_complexity}"
    )
    private String password;

    @NotBlank(message = "{validation.not_blank}")
    private String confirmPassword;
}

