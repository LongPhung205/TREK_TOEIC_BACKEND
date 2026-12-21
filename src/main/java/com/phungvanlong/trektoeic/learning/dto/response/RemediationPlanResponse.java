package com.phungvanlong.trektoeic.learning.dto.response;

import lombok.*;
import com.phungvanlong.trektoeic.exam.dto.response.DiagnosticGroupDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanStatus;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemediationPlanResponse {

    private Long id;
    private Long baselineAttemptId;
    private String baselineTestTitle;
    private Integer targetDays;
    private RemediationPlanStatus status;
    private List<DiagnosticGroupDto> baselineWrongGroups;
    private List<RemediationPlanDayResponse> days;
}
