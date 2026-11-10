package com.phungvanlong.trektoeic.teacher.dto.request;

import com.phungvanlong.trektoeic.teacher.enums.EvaluationPeriod;
import jakarta.validation.constraints.NotBlank;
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
public class CreateEvaluationRequest {

    @NotNull(message = "Mã lớp học không được để trống")
    private Long classId;

    @NotNull(message = "Mã học viên không được để trống")
    private Long studentId;

    @NotNull(message = "Kỳ đánh giá không được để trống")
    @Builder.Default
    private EvaluationPeriod evaluationPeriod = EvaluationPeriod.MID_TERM;

    @NotBlank(message = "Đánh giá kỹ năng Nghe không được để trống")
    private String listeningAssessment;

    @NotBlank(message = "Đánh giá kỹ năng Đọc không được để trống")
    private String readingAssessment;

    @NotBlank(message = "Đánh giá thái độ không được để trống")
    private String attitudeAssessment;

    @NotBlank(message = "Đề xuất lộ trình học tập không được để trống")
    private String recommendedAction;
}

