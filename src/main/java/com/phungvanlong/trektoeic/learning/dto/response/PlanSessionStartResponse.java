package com.phungvanlong.trektoeic.learning.dto.response;

import lombok.*;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanSessionStartResponse {

    private Long planId;
    private Integer dayNumber;
    private AttemptStartResponse attempt;
}
