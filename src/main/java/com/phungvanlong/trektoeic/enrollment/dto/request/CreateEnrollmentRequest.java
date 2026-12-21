package com.phungvanlong.trektoeic.enrollment.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Request payload for creating a new course enrollment seat reservation (DK03).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateEnrollmentRequest {

    @NotNull(message = "{validation.not_null}")
    private Long classId;

    @NotBlank(message = "{validation.not_blank}")
    private String studentName;

    @NotBlank(message = "{validation.not_blank}")
    @Pattern(regexp = "^0[0-9]{9}$", message = "{validation.invalid_phone}")
    private String studentPhone;

    @NotBlank(message = "{validation.not_blank}")
    @Email(message = "{validation.invalid_email}")
    private String studentEmail;

    private String voucherCode;

    private String note;

    @AssertTrue(message = "{validation.terms_must_be_agreed}")
    private boolean termsAgreed;
}

