package com.phungvanlong.trektoeic.learning.service;

import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;

public interface RemediationPlanService {

    RemediationPlanResponse createPlan(CreateRemediationPlanRequest request);

    RemediationPlanResponse getPlan(Long planId);
}
