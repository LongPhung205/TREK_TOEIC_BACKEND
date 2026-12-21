package com.phungvanlong.trektoeic.consultation.dto;

import lombok.*;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Data
public class CreateConsultationRequest {
    @NotBlank
    @Size(max = 150)
    private String fullName;
    @NotBlank
    @Pattern(regexp = "^[+0-9() .-]{8,30}$")
    private String phone;
    @Size(max = 500)
    private String socialLink;
    @Size(max = 200)
    private String school;
    @NotBlank
    @Size(max = 30)
    private String purpose;
    @NotBlank
    @Size(max = 30)
    private String currentLevel;
    @NotBlank
    @Size(max = 30)
    private String targetScore;
    @NotBlank
    @Size(max = 30)
    private String trackType;
    @NotBlank
    @Size(max = 30)
    private String contactTime;
}
