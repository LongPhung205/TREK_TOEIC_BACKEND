package com.phungvanlong.trektoeic.exam.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentAnswerDto {

    @NotNull(message = "{validation.not_null}")
    private Long questionId;

    private String option;

    @Builder.Default
    private Boolean flagged = false;
}
