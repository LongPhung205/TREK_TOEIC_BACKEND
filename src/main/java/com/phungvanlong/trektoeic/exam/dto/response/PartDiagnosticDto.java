package com.phungvanlong.trektoeic.exam.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartDiagnosticDto {

    private Short partNumber;
    private String partName;
    private String section;
    private Integer totalQuestions;
    private Integer answeredCount;
    private Integer correctCount;
    private Integer wrongCount;
    private Integer unattemptedCount;
    private Double wrongRate;
    private Double accuracyPercentage;
}
