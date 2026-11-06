package com.phungvanlong.trektoeic.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 100, message = "{validation.size_max}")
    private String fullName;

    @NotBlank(message = "{validation.not_blank}")
    @Email(message = "{validation.invalid_email}")
    @Size(max = 150, message = "{validation.size_max}")
    private String email;

    @NotBlank(message = "{validation.not_blank}")
    @Pattern(regexp = "^0\\d{9}$", message = "{validation.invalid_phone}")
    private String phoneNumber;

    @NotBlank(message = "{validation.not_blank}")
    @Size(min = 8, max = 50, message = "{validation.size_between}")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$",
            message = "{validation.password_complexity}"
    )
    private String password;

    @NotBlank(message = "{validation.not_blank}")
    private String rePassword;

    @Min(value = 10, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Integer targetScore;
}
