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
public class DiagnosticGroupDto {

    private Short partNumber;
    private String questionType;
    private String topicTag;
    private String label;
    private Integer totalCount;
    private Integer answeredCount;
    private Integer wrongCount;
    private Integer unattemptedCount;
    private Double wrongRate;
}
