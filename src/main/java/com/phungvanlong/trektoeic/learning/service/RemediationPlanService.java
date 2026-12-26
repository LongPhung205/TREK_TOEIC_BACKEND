package com.phungvanlong.trektoeic.learning.service;

import java.util.List;
import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanSessionStartResponse;
import com.phungvanlong.trektoeic.learning.dto.response.AvailabilityPreviewResponse;

public interface RemediationPlanService {

    RemediationPlanResponse createPlan(CreateRemediationPlanRequest request);

    RemediationPlanResponse getPlan(Long planId);

    List<RemediationPlanResponse> getMyPlans();

    PlanSessionStartResponse startDay(Long planId, Integer dayNumber, Integer durationMinutes);

    AvailabilityPreviewResponse previewAvailability(String message, String history);

    com.phungvanlong.trektoeic.learning.dto.response.PlanBaselineResponse getBaseline();

    void refreshFromCompletedAttempt(Long attemptId);
}
