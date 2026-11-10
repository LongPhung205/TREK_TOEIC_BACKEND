package com.phungvanlong.trektoeic.teacher.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GradeSubmissionRequest {

    @NotNull(message = "Điểm số không được để trống")
    @Min(value = 0, message = "Điểm số tối thiểu là 0")
    @Max(value = 990, message = "Điểm số không vượt quá 990")
    private Double score;

    private String teacherFeedback;
}

