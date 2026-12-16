package com.phungvanlong.trektoeic.learning.mapper;

import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanSessionStartResponse;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanDayResponse;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlan;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LearningMapper {
    public PlanSessionStartResponse toSessionStartResponse(Long planId, RemediationPlanDay day,
                                                           AttemptStartResponse attempt) {
        return PlanSessionStartResponse.builder().planId(planId).dayNumber(day.getDayNumber())
            .attempt(attempt).build();
    }

    public RemediationPlanDayResponse toPlanDayResponse(RemediationPlanDay day, int answered, int correct,
                                                        double accuracy) {
        return RemediationPlanDayResponse.builder().id(day.getId()).dayNumber(day.getDayNumber())
            .dayType(day.getDayType()).focusPartNumber(day.getFocusPartNumber())
            .focusQuestionType(day.getFocusQuestionType()).focusTopicTag(day.getFocusTopicTag())
            .focusLabel(day.getFocusLabel()).attemptId(day.getAttempt() == null ? null : day.getAttempt().getId())
            .status(day.getStatus()).answeredCount(answered).correctCount(correct)
            .accuracyPercentage(accuracy).mastered(day.isMastered()).build();
    }

    public RemediationPlanResponse toPlanResponse(RemediationPlan plan, AttemptDiagnosticResponse diagnostic,
                                                  List<RemediationPlanDayResponse> days) {
        return RemediationPlanResponse.builder().id(plan.getId())
            .baselineAttemptId(plan.getBaselineAttempt().getId())
            .baselineTestTitle(plan.getBaselineAttempt().getTest().getTitle())
            .targetDays(plan.getTargetDays()).status(plan.getStatus())
            .baselineWrongGroups(diagnostic.getWrongGroups()).days(days).build();
    }
}
