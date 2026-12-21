package com.phungvanlong.trektoeic.account.dto.request;

import lombok.*;
import lombok.Getter;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.Gender;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Getter
@Setter
public class AdminCreateAccountRequest {

    @NotBlank
    @Email
    @Size(max = 150)
    private String email;

    @NotBlank
    @Pattern(regexp = "^0\\d{9}$")
    private String phoneNumber;

    @NotBlank
    @Size(min = 8, max = 50)
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$")
    private String password;

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "^[\\p{L}\\s]+$")
    private String fullName;

    @NotNull
    private RoleType role;

    @NotNull
    private AccountStatus statusAccount;

    private Gender gender;

    private LocalDate dateOfBirth;

    @Min(10)
    @Max(990)
    private Integer targetScore;

    @Size(max = 30)
    private String teacherCode;

    @Size(max = 150)
    private String specialization;

    @Min(0)
    @Max(990)
    private Integer toeicScore;

    @Min(0)
    @Max(60)
    private Integer experienceYears;

    @Size(max = 2000)
    private String certificateDetails;
}
