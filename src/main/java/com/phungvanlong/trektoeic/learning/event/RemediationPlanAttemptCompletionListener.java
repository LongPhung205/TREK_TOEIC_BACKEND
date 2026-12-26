package com.phungvanlong.trektoeic.learning.event;

import com.phungvanlong.trektoeic.learning.service.RemediationPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RemediationPlanAttemptCompletionListener {
    private final RemediationPlanService remediationPlanService;

    @TransactionalEventListener
    public void onAttemptCompleted(ExamAttemptCompletedEvent event) {
        remediationPlanService.refreshFromCompletedAttempt(event.attemptId());
    }
}
