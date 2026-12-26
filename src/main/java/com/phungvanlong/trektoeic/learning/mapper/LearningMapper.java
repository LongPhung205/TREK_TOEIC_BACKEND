package com.phungvanlong.trektoeic.learning.mapper;

import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanSessionStartResponse;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanDayResponse;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlan;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface LearningMapper {

    @Mapping(target = "planId", source = "planId")
    @Mapping(target = "dayNumber", source = "day.dayNumber")
    @Mapping(target = "attempt", source = "attempt")
    PlanSessionStartResponse toSessionStartResponse(Long planId, RemediationPlanDay day, AttemptStartResponse attempt);

    @Mapping(target = "attemptId", source = "day.attempt.id")
    @Mapping(target = "answeredCount", source = "answered")
    @Mapping(target = "correctCount", source = "correct")
    @Mapping(target = "accuracyPercentage", source = "accuracy")
    RemediationPlanDayResponse toPlanDayResponse(RemediationPlanDay day, int answered, int correct, double accuracy);

    @Mapping(target = "baselineAttemptId", source = "plan.baselineAttempt.id")
    @Mapping(target = "baselineTestTitle", source = "plan.baselineAttempt.test.title")
    @Mapping(target = "baselineWrongGroups", source = "diagnostic.wrongGroups")
    @Mapping(target = "days", source = "days")
    @Mapping(target = "weeklyAvailabilitySlots", ignore = true)
    RemediationPlanResponse toPlanResponse(RemediationPlan plan, AttemptDiagnosticResponse diagnostic,
                                           List<RemediationPlanDayResponse> days);
}
