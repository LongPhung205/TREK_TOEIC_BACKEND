package com.phungvanlong.trektoeic.course.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateCurriculumLessonRequest {

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    @Max(value = 100, message = "{validation.max_value}")
    private Integer sessionOrder;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 255, message = "{validation.size_max}")
    private String lessonTitle;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 100, message = "{validation.size_max}")
    private String targetSkills;

    private String lessonContent;

    @Size(max = 500, message = "{validation.size_max}")
    private String materialsUrl;

    @Size(max = 500, message = "{validation.size_max}")
    private String audioMaterialsUrl;
}

