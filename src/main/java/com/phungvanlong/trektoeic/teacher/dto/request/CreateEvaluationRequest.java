package com.phungvanlong.trektoeic.teacher.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.teacher.enums.EvaluationPeriod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateEvaluationRequest {

    @NotNull(message = "{validation.not_null}")
    private Long classId;

    @NotNull(message = "{validation.not_null}")
    private Long studentId;

    @NotNull(message = "{validation.not_null}")
    @Builder.Default
    private EvaluationPeriod evaluationPeriod = EvaluationPeriod.MID_TERM;

    @NotBlank(message = "{validation.not_blank}")
    private String listeningAssessment;

    @NotBlank(message = "{validation.not_blank}")
    private String readingAssessment;

    @NotBlank(message = "{validation.not_blank}")
    private String attitudeAssessment;

    @NotBlank(message = "{validation.not_blank}")
    private String recommendedAction;
}

