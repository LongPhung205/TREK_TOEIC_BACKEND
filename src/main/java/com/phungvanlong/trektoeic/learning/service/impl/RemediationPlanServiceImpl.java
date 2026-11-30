package com.phungvanlong.trektoeic.learning.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.DiagnosticGroupDto;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.exam.service.StudentExamService;
import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanDayResponse;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlan;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayStatus;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayType;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanStatus;
import com.phungvanlong.trektoeic.learning.repository.RemediationPlanRepository;
import com.phungvanlong.trektoeic.learning.service.RemediationPlanService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RemediationPlanServiceImpl implements RemediationPlanService {

    private static final String MIXED_REVIEW_LABEL = "Ôn tập tổng hợp";

    private final RemediationPlanRepository planRepository;
    private final AccountRepository accountRepository;
    private final ExamAttemptRepository attemptRepository;
    private final StudentExamService studentExamService;

    @Override
    @Transactional
    public RemediationPlanResponse createPlan(CreateRemediationPlanRequest request) {
        Long accountId = SecurityUtils.getCurrentUserId();
        ExamAttempt baseline = attemptRepository.findByIdAndAccountId(request.getBaselineAttemptId(), accountId)
                .orElseThrow(() -> new AppException(ErrorCode.ATTEMPT_NOT_FOUND));
        if (baseline.getStatus() != AttemptStatus.COMPLETED) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_COMPLETED);
        }

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        AttemptDiagnosticResponse diagnostic = studentExamService.getAttemptDiagnostic(baseline.getId());
        List<DiagnosticGroupDto> priorities = diagnostic.getWrongGroups();

        RemediationPlan plan = new RemediationPlan();
        plan.setAccount(account);
        plan.setBaselineAttempt(baseline);
        plan.setTargetDays(request.getTargetDays());
        plan.setStatus(RemediationPlanStatus.ACTIVE);

        List<RemediationPlanDay> days = new ArrayList<>();
        int studyOrdinal = 0;
        for (int dayNumber = 1; dayNumber <= request.getTargetDays(); dayNumber++) {
            RemediationPlanDay day = new RemediationPlanDay();
            day.setPlan(plan);
            day.setDayNumber(dayNumber);
            day.setStatus(RemediationPlanDayStatus.PLANNED);
            day.setAnsweredCount(0);
            day.setCorrectCount(0);

            if (dayNumber % 7 == 0) {
                day.setDayType(RemediationPlanDayType.FULL_TEST);
                day.setFocusLabel("Full test");
            } else {
                day.setDayType(RemediationPlanDayType.STUDY);
                if (priorities == null || priorities.isEmpty()) {
                    day.setFocusLabel(MIXED_REVIEW_LABEL);
                } else {
                    DiagnosticGroupDto focus = priorities.get(studyOrdinal % priorities.size());
                    day.setFocusPartNumber(focus.getPartNumber());
                    day.setFocusQuestionType(focus.getQuestionType());
                    day.setFocusTopicTag(focus.getTopicTag());
                    day.setFocusLabel(focus.getLabel());
                }
                studyOrdinal++;
            }
            days.add(day);
        }
        plan.setDays(days);
        RemediationPlan saved = planRepository.save(plan);
        return toResponse(saved, diagnostic);
    }

    @Override
    @Transactional(readOnly = true)
    public RemediationPlanResponse getPlan(Long planId) {
        Long accountId = SecurityUtils.getCurrentUserId();
        RemediationPlan plan = planRepository.findByIdAndAccount_IdAndIsDeletedFalse(planId, accountId)
                .orElseThrow(() -> new AppException(ErrorCode.ACCESS_DENIED));
        AttemptDiagnosticResponse diagnostic = studentExamService.getAttemptDiagnostic(plan.getBaselineAttempt().getId());
        return toResponse(plan, diagnostic);
    }

    private static RemediationPlanResponse toResponse(RemediationPlan plan, AttemptDiagnosticResponse diagnostic) {
        List<RemediationPlanDayResponse> days = plan.getDays().stream().map(day -> {
            int answered = day.getAnsweredCount() == null ? 0 : day.getAnsweredCount();
            int correct = day.getCorrectCount() == null ? 0 : day.getCorrectCount();
            double accuracy = answered == 0 ? 0.0 : Math.round(correct * 1000.0 / answered) / 10.0;
            return RemediationPlanDayResponse.builder()
                    .id(day.getId())
                    .dayNumber(day.getDayNumber())
                    .dayType(day.getDayType())
                    .focusPartNumber(day.getFocusPartNumber())
                    .focusQuestionType(day.getFocusQuestionType())
                    .focusTopicTag(day.getFocusTopicTag())
                    .focusLabel(day.getFocusLabel())
                    .attemptId(day.getAttempt() == null ? null : day.getAttempt().getId())
                    .status(day.getStatus())
                    .answeredCount(answered)
                    .correctCount(correct)
                    .accuracyPercentage(accuracy)
                    .mastered(day.isMastered())
                    .build();
        }).toList();
        return RemediationPlanResponse.builder()
                .id(plan.getId())
                .baselineAttemptId(plan.getBaselineAttempt().getId())
                .baselineTestTitle(plan.getBaselineAttempt().getTest().getTitle())
                .targetDays(plan.getTargetDays())
                .status(plan.getStatus())
                .baselineWrongGroups(diagnostic.getWrongGroups())
                .days(days)
                .build();
    }
}
