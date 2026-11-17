package com.phungvanlong.trektoeic.exam.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentAnswerDto {

    @NotNull(message = "questionId không được để trống")
    private Long questionId;

    private String option;

    @Builder.Default
    private Boolean flagged = false;
}
