package com.phungvanlong.trektoeic.account.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.Gender;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminUpdateAccountRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Email(message = "{validation.invalid_email}")
    private String email;

    @NotBlank(message = "{validation.not_blank}")
    @Pattern(regexp = "^0\\d{9}$", message = "{validation.invalid_phone}")
    private String phoneNumber;

    @Size(min = 6, message = "{validation.size_min}")
    private String newPassword;

    @NotNull(message = "{validation.not_null}")
    private RoleType role;

    @NotNull(message = "{validation.not_null}")
    private AccountStatus statusAccount;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 100, message = "{validation.size_max}")
    @Pattern(regexp = "^[\\p{L}\\s]+$", message = "{validation.full_name_letters_only}")
    private String fullName;

    private Gender gender;

    @PastOrPresent(message = "{validation.past_or_present}")
    private LocalDate dateOfBirth;

    @Size(max = 255, message = "{validation.size_max}")
    private String address;

    @Size(max = 500, message = "{validation.size_max}")
    private String bio;

    private String avatarUrl;

    // Trường thông tin chuyên biệt cho STUDENT
    @Min(value = 10, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Integer targetScore;

    @Min(value = 0, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Integer placementScore;

    // Trường thông tin chuyên biệt cho TEACHER
    @Size(max = 50, message = "{validation.size_max}")
    private String teacherCode;

    @Size(max = 150, message = "{validation.size_max}")
    private String specialization;

    @Min(value = 0, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Integer toeicScore;

    @Min(value = 0, message = "{validation.min_value}")
    @Max(value = 60, message = "{validation.max_value}")
    private Integer experienceYears;

    private String certificateDetails;
}
