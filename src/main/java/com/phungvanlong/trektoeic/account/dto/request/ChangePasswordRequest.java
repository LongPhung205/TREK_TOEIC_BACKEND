package com.phungvanlong.trektoeic.account.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChangePasswordRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String currentPassword;

    @NotBlank(message = "{validation.not_blank}")
    @Size(min = 8, max = 50, message = "{validation.size_between}")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$",
            message = "{validation.password_complexity}"
    )
    private String newPassword;

    @NotBlank(message = "{validation.not_blank}")
    private String confirmPassword;
}
