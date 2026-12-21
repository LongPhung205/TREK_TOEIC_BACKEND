package com.phungvanlong.trektoeic.learning.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayStatus;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemediationPlanDayResponse {

    private Long id;
    private Integer dayNumber;
    private RemediationPlanDayType dayType;
    private Short focusPartNumber;
    private String focusQuestionType;
    private String focusTopicTag;
    private String focusLabel;
    private Long attemptId;
    private RemediationPlanDayStatus status;
    private Integer answeredCount;
    private Integer correctCount;
    private Double accuracyPercentage;
    private boolean mastered;
}
