package com.phungvanlong.trektoeic.teacher.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GradeSubmissionRequest {

    @NotNull(message = "{validation.not_null}")
    @Min(value = 0, message = "{validation.min_value}")
    @Max(value = 990, message = "{validation.max_value}")
    private Double score;

    private String teacherFeedback;
}

