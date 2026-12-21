package com.phungvanlong.trektoeic.account.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.enums.Gender;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateProfileRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 100, message = "{validation.size_max}")
    @Pattern(regexp = "^[\\p{L}\\s]+$", message = "{validation.full_name_letters_only}")
    private String fullName;

    @NotBlank(message = "{validation.not_blank}")
    @Pattern(regexp = "^0\\d{9}$", message = "{validation.invalid_phone}")
    private String phoneNumber;

    private Gender gender;

    @PastOrPresent(message = "{validation.past_or_present}")
    private LocalDate dateOfBirth;

    @Size(max = 255, message = "{validation.size_max}")
    private String address;

    @Size(max = 500, message = "{validation.size_max}")
    private String bio;

    // Trường thông tin chuyên biệt cho STUDENT
    @Min(value = 10, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Integer targetScore;

    // Trường thông tin chuyên biệt cho TEACHER
    @Size(max = 150, message = "{validation.size_max}")
    private String specialization;

    @Min(value = 0, message = "{validation.min_value}")
    @Max(value = 60, message = "{validation.max_value}")
    private Integer experienceYears;

    private String certificateDetails;
}
