package com.phungvanlong.trektoeic.learning.service;

import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanSessionStartResponse;

public interface RemediationPlanService {

    RemediationPlanResponse createPlan(CreateRemediationPlanRequest request);

    RemediationPlanResponse getPlan(Long planId);

    PlanSessionStartResponse startDay(Long planId, Integer dayNumber);
}
