package com.phungvanlong.trektoeic.course.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request payload for creating a new training course.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCourseRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 50, message = "{validation.size_max}")
    private String courseCode;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 200, message = "{validation.size_max}")
    private String courseName;

    @Size(max = 200, message = "{validation.size_max}")
    private String courseNameEn;

    @NotNull(message = "{validation.not_null}")
    private Long categoryId;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 0, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Integer targetScore;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    private Integer durationWeeks;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    private Integer totalSessions;

    @NotNull(message = "{validation.not_null}")
    @DecimalMin(value = "0.0", inclusive = true, message = "{validation.decimal_min}")
    private BigDecimal originalFee;

    @DecimalMin(value = "0.0", inclusive = true, message = "{validation.decimal_min}")
    private BigDecimal discountedFee;

    @Size(max = 255, message = "{validation.size_max}")
    private String bannerUrl;

    private String syllabus;
}
