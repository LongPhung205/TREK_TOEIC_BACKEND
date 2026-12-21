package com.phungvanlong.trektoeic.classroom.dto.request;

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
public class CreateCampusRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 50, message = "{validation.size_max}")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "{validation.campus_code_format}")
    private String code;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 100, message = "{validation.size_max}")
    private String name;

    @Size(max = 255, message = "{validation.size_max}")
    private String address;

    @Size(max = 20, message = "{validation.size_max}")
    private String phone;

    @Size(max = 500, message = "{validation.size_max}")
    private String imageUrl;

    @Builder.Default
    private String status = "ACTIVE";
}

