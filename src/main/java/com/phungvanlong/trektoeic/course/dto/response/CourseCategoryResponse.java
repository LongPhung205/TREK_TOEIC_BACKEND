package com.phungvanlong.trektoeic.course.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Response DTO for course category group.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CourseCategoryResponse {

    private Long id;
    private String categoryCode;
    private String categoryName;
    private String categoryNameEn;
    private String description;
}

