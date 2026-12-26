package com.phungvanlong.trektoeic.learning.service.impl;

import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.dto.response.DiagnosticGroupDto;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.exam.entity.ExamAnswer;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import com.phungvanlong.trektoeic.exam.repository.ExamAnswerRepository;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.exam.service.StudentExamService;
import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest;
import com.phungvanlong.trektoeic.learning.dto.response.PlanSessionStartResponse;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanDayResponse;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlan;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayStatus;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayType;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanStatus;
import com.phungvanlong.trektoeic.learning.mapper.LearningMapper;
import com.phungvanlong.trektoeic.learning.repository.RemediationPlanDayRepository;
import com.phungvanlong.trektoeic.learning.repository.RemediationPlanRepository;
import com.phungvanlong.trektoeic.learning.service.RemediationPlanService;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanAvailabilitySlot;
import com.phungvanlong.trektoeic.learning.repository.RemediationPlanAvailabilitySlotRepository;
import com.phungvanlong.trektoeic.learning.dto.response.AvailabilityPreviewResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanBaselineResponse;
import com.phungvanlong.trektoeic.learning.ai.AvailabilityChat;
import com.phungvanlong.trektoeic.learning.ai.AvailabilityTools;
import org.springframework.beans.factory.ObjectProvider;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RemediationPlanServiceImpl implements RemediationPlanService {

    private static final String MIXED_REVIEW_LABEL = "\u00d4n t\u1eadp t\u1ed5ng h\u1ee3p";

    private final RemediationPlanRepository planRepository;
    private final RemediationPlanDayRepository dayRepository;
    private final AccountRepository accountRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamAnswerRepository answerRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final ToeicTestRepository testRepository;
    private final StudentExamService studentExamService;
    private final LearningMapper learningMapper;
    private final RemediationPlanAvailabilitySlotRepository availabilityRepository;
    private final ObjectProvider<AvailabilityChat> availabilityChat;
    private final AvailabilityTools availabilityTools;

    @Override
    @Transactional
    public RemediationPlanResponse createPlan(CreateRemediationPlanRequest request) {
        Long accountId = SecurityUtils.getCurrentUserId();
        ExamAttempt baseline = attemptRepository.findByIdAndAccountId(request.getBaselineAttemptId(), accountId)
            .orElseThrow(() -> new AppException(ErrorCode.ATTEMPT_NOT_FOUND));
        if (baseline.getStatus() != AttemptStatus.COMPLETED) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_COMPLETED);
        }
        if (baseline.getMode() != AttemptMode.FULL_TEST || baseline.getTest().getTestType() != TestType.FULL_TEST)
            throw new AppException(ErrorCode.ATTEMPT_NOT_COMPLETED);
        Account account = accountRepository.findById(accountId)
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        AttemptDiagnosticResponse diagnostic = studentExamService.getAttemptDiagnostic(baseline.getId());
        List<DiagnosticGroupDto> priorities = diagnostic.getWrongGroups();

        RemediationPlan plan = new RemediationPlan();
        plan.setAccount(account);
        plan.setBaselineAttempt(baseline);
        plan.setTargetDays(request.getTargetDays());
        plan.setStatus(RemediationPlanStatus.ACTIVE);
        plan.setDays(new ArrayList<>());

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
                    setMixedReview(day);
                } else {
                    applyFocus(day, priorities.get(studyOrdinal % priorities.size()));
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
    public AvailabilityPreviewResponse previewAvailability(String message, String history) {
        AvailabilityChat chat = availabilityChat.getIfAvailable();
        if (chat == null) return new AvailabilityPreviewResponse("Trợ lý lịch học hiện chưa được cấu hình. Bạn có thể nhập slot bằng biểu mẫu.", List.of());
        String reply = chat.chat(history == null ? "" : history, message == null ? "" : message);
        List<CreateRemediationPlanRequest.AvailabilitySlotRequest> slots = availabilityTools.consume();
        if (slots == null) slots = List.of();
        return new AvailabilityPreviewResponse(reply, slots);
    }

    @Override
    @Transactional(readOnly = true)
    public PlanBaselineResponse getBaseline() {
        return attemptRepository.findFirstByAccount_IdAndStatusAndModeAndTest_TestTypeOrderBySubmittedAtDesc(
                SecurityUtils.getCurrentUserId(), AttemptStatus.COMPLETED, AttemptMode.FULL_TEST, TestType.FULL_TEST)
            .map(attempt -> new PlanBaselineResponse(attempt.getId(), attempt.getTest().getTitle())).orElse(null);
    }

    @Override
    @Transactional
    public void refreshFromCompletedAttempt(Long attemptId) {
        dayRepository.findByAttempt_IdAndIsDeletedFalse(attemptId).ifPresent(day -> synchronizeProgress(day.getPlan()));
    }

    @Override
    @Transactional
    public RemediationPlanResponse getPlan(Long planId) {
        Long accountId = SecurityUtils.getCurrentUserId();
        RemediationPlan plan = getOwnedPlan(planId, accountId);
        synchronizeProgress(plan);
        AttemptDiagnosticResponse baseline = studentExamService.getAttemptDiagnostic(plan.getBaselineAttempt().getId());
        return toResponse(plan, baseline);
    }

    @Override
    @Transactional
    public List<RemediationPlanResponse> getMyPlans() {
        Long accountId = SecurityUtils.getCurrentUserId();
        return planRepository.findByAccount_IdAndIsDeletedFalseOrderByCreatedAtDesc(accountId).stream()
            .map(plan -> {
                synchronizeProgress(plan);
                AttemptDiagnosticResponse baseline = studentExamService.getAttemptDiagnostic(plan.getBaselineAttempt().getId());
                return toResponse(plan, baseline);
            })
            .toList();
    }

    @Override
    @Transactional
    public PlanSessionStartResponse startDay(Long planId, Integer dayNumber, Integer durationMinutes) {
        Long accountId = SecurityUtils.getCurrentUserId();
        RemediationPlan plan = getOwnedPlan(planId, accountId);
        synchronizeProgress(plan);
        List<RemediationPlanDay> days = dayRepository.findByPlan_IdAndIsDeletedFalseOrderByDayNumberAsc(planId);
        RemediationPlanDay day = days.stream().filter(candidate -> candidate.getDayNumber().equals(dayNumber))
            .findFirst().orElseThrow(() -> new AppException(ErrorCode.REMEDIATION_DAY_NOT_AVAILABLE));

        if (day.getAttempt() != null && day.getAttempt().getStatus() == AttemptStatus.IN_PROGRESS) {
            return sessionResponse(planId, day, studentExamService.getInProgressAttemptStart(day.getAttempt().getId()));
        }
        if (plan.getStatus() == RemediationPlanStatus.COMPLETED
            || day.getStatus() == RemediationPlanDayStatus.COMPLETED
            || !Integer.valueOf(nextDayNumber(days)).equals(dayNumber)) {
            throw new AppException(ErrorCode.REMEDIATION_DAY_NOT_AVAILABLE);
        }
        if (durationMinutes == null || durationMinutes < 15 || durationMinutes > 480)
            throw new AppException(ErrorCode.VALIDATION_FAILED);
        day.setDurationMinutes(durationMinutes);

        AttemptStartResponse attempt;
        if (day.getDayType() == RemediationPlanDayType.FULL_TEST) {
            ToeicTest test = selectFullTest(accountId, days, day.getDurationMinutes());
            attempt = studentExamService.startRemediationFullTest(planId, day.getId(), test.getId());
        } else {
            List<DiagnosticGroupDto> priorities = latestPriorities(plan, days);
            List<Long> questionIds = selectPracticeQuestionIds(plan, day, days, priorities);
            if (questionIds.isEmpty()) {
                throw new AppException(ErrorCode.REMEDIATION_SESSION_UNAVAILABLE);
            }
            attempt = studentExamService.startRemediationPractice(planId, day.getId(), questionIds);
        }

        ExamAttempt savedAttempt = attemptRepository.findByIdAndAccountId(attempt.getAttemptId(), accountId)
            .orElseThrow(() -> new AppException(ErrorCode.ATTEMPT_NOT_FOUND));
        day.setAttempt(savedAttempt);
        day.setStatus(RemediationPlanDayStatus.IN_PROGRESS);
        dayRepository.save(day);
        return sessionResponse(planId, day, attempt);
    }

    private RemediationPlan getOwnedPlan(Long planId, Long accountId) {
        return planRepository.findByIdAndAccount_IdAndIsDeletedFalse(planId, accountId)
            .orElseThrow(() -> new AppException(ErrorCode.ACCESS_DENIED));
    }

    private int nextDayNumber(List<RemediationPlanDay> days) {
        return days.stream()
            .filter(day -> day.getStatus() != RemediationPlanDayStatus.COMPLETED)
            .map(RemediationPlanDay::getDayNumber)
            .min(Integer::compareTo)
            .orElse(Integer.MAX_VALUE);
    }

    private List<DiagnosticGroupDto> synchronizeProgress(RemediationPlan plan) {
        List<RemediationPlanDay> days = dayRepository
            .findByPlan_IdAndIsDeletedFalseOrderByDayNumberAsc(plan.getId());
        List<DiagnosticGroupDto> priorities = studentExamService
            .getAttemptDiagnostic(plan.getBaselineAttempt().getId()).getWrongGroups();
        Set<GroupKey> mastered = new HashSet<>();
        int nextPriorityIndex = 0;

        for (RemediationPlanDay day : days) {
            ExamAttempt attempt = day.getAttempt();
            if (attempt != null && attempt.getStatus() == AttemptStatus.COMPLETED) {
                List<ExamAnswer> answers = answerRepository.findByAttemptId(attempt.getId());
                int answered = (int) answers.stream().filter(RemediationPlanServiceImpl::wasAnswered).count();
                int correct = (int) answers.stream()
                    .filter(answer -> RemediationPlanServiceImpl.wasAnswered(answer)
                        && Boolean.TRUE.equals(answer.getIsCorrect())).count();
                day.setAnsweredCount(answered);
                day.setCorrectCount(correct);
                day.setStatus(RemediationPlanDayStatus.COMPLETED);
                if (day.getDayType() == RemediationPlanDayType.STUDY) {
                    boolean passed = answered > 0 && correct * 100 >= answered * 70;
                    day.setMastered(passed);
                    GroupKey focus = GroupKey.of(day);
                    if (passed) {
                        mastered.add(focus);
                        nextPriorityIndex = indexAfter(priorities, focus, nextPriorityIndex);
                    } else {
                        mastered.remove(focus);
                        nextPriorityIndex = indexOf(priorities, focus, nextPriorityIndex);
                    }
                } else {
                    day.setMastered(false);
                    priorities = studentExamService.getAttemptDiagnostic(attempt.getId()).getWrongGroups();
                    mastered.clear();
                    nextPriorityIndex = 0;
                }
            } else if (attempt != null && attempt.getStatus() == AttemptStatus.ABANDONED) {
                day.setAttempt(null);
                day.setStatus(RemediationPlanDayStatus.PLANNED);
                day.setAnsweredCount(0);
                day.setCorrectCount(0);
                day.setMastered(false);
            } else if (attempt != null) {
                day.setStatus(RemediationPlanDayStatus.IN_PROGRESS);
                if (day.getDayType() == RemediationPlanDayType.STUDY) {
                    nextPriorityIndex = indexAfter(priorities, GroupKey.of(day), nextPriorityIndex);
                }
            } else if (day.getDayType() == RemediationPlanDayType.STUDY) {
                DiagnosticGroupDto focus = nextFocus(priorities, mastered, nextPriorityIndex);
                if (focus == null) {
                    setMixedReview(day);
                } else {
                    applyFocus(day, focus);
                    nextPriorityIndex = (indexOf(priorities, GroupKey.of(focus), nextPriorityIndex) + 1)
                        % priorities.size();
                }
            }
            dayRepository.save(day);
        }

        boolean complete = !days.isEmpty()
            && days.stream().allMatch(day -> day.getStatus() == RemediationPlanDayStatus.COMPLETED);
        plan.setStatus(complete ? RemediationPlanStatus.COMPLETED : RemediationPlanStatus.ACTIVE);
        planRepository.save(plan);
        return priorities == null ? List.of() : priorities;
    }

    private List<DiagnosticGroupDto> latestPriorities(RemediationPlan plan, List<RemediationPlanDay> days) {
        RemediationPlanDay latestCompletedFullTest = days.stream()
            .filter(day -> day.getDayType() == RemediationPlanDayType.FULL_TEST
                && day.getAttempt() != null
                && day.getAttempt().getStatus() == AttemptStatus.COMPLETED)
            .max(Comparator.comparing(RemediationPlanDay::getDayNumber))
            .orElse(null);
        Long attemptId = latestCompletedFullTest == null
            ? plan.getBaselineAttempt().getId() : latestCompletedFullTest.getAttempt().getId();
        return studentExamService.getAttemptDiagnostic(attemptId).getWrongGroups();
    }

    private static DiagnosticGroupDto nextFocus(List<DiagnosticGroupDto> priorities, Set<GroupKey> mastered,
                                                int startIndex) {
        if (priorities == null || priorities.isEmpty()) return null;
        for (int offset = 0; offset < priorities.size(); offset++) {
            DiagnosticGroupDto group = priorities.get((startIndex + offset) % priorities.size());
            if (!mastered.contains(GroupKey.of(group))) return group;
        }
        return null;
    }

    private static int indexOf(List<DiagnosticGroupDto> groups, GroupKey key, int fallback) {
        if (groups == null || groups.isEmpty()) return 0;
        for (int index = 0; index < groups.size(); index++) {
            if (GroupKey.of(groups.get(index)).equals(key)) return index;
        }
        return Math.floorMod(fallback, groups.size());
    }

    private static int indexAfter(List<DiagnosticGroupDto> groups, GroupKey key, int fallback) {
        if (groups == null || groups.isEmpty()) return 0;
        return (indexOf(groups, key, fallback) + 1) % groups.size();
    }

    private static void applyFocus(RemediationPlanDay day, DiagnosticGroupDto focus) {
        day.setFocusPartNumber(focus.getPartNumber());
        day.setFocusQuestionType(focus.getQuestionType());
        day.setFocusTopicTag(focus.getTopicTag());
        day.setFocusLabel(focus.getLabel());
    }

    private static void setMixedReview(RemediationPlanDay day) {
        day.setFocusPartNumber(null);
        day.setFocusQuestionType(null);
        day.setFocusTopicTag(null);
        day.setFocusLabel(MIXED_REVIEW_LABEL);
    }

    private List<Long> selectPracticeQuestionIds(RemediationPlan plan, RemediationPlanDay day,
                                                 List<RemediationPlanDay> days,
                                                 List<DiagnosticGroupDto> priorities) {
        Set<Long> excluded = new HashSet<>();
        answerRepository.findByAttemptId(plan.getBaselineAttempt().getId()).stream()
            .map(answer -> answer.getQuestion().getId()).forEach(excluded::add);
        for (RemediationPlanDay previous : days) {
            if (previous.getDayNumber() >= day.getDayNumber() || previous.getAttempt() == null
                || previous.getAttempt().getMode() != AttemptMode.PRACTICE_REMEDIATION) continue;
            parseStoredIds(previous.getAttempt().getPracticeQuestionIds()).forEach(excluded::add);
        }

        if (day.getFocusPartNumber() != null) {
            List<Question> candidates = testQuestionRepository.findPublishedPracticeQuestions(TestStatus.PUBLISHED,
                day.getFocusPartNumber(), day.getFocusQuestionType(), day.getFocusTopicTag());
            return chooseFresh(candidates, excluded, sessionQuestionLimit(day)).stream().map(Question::getId).toList();
        }
        return selectWeightedReviewQuestions(priorities, excluded, sessionQuestionLimit(day)).stream().map(Question::getId).toList();
    }

    private int sessionQuestionLimit(RemediationPlanDay day) {
        int duration = day.getDurationMinutes() == null ? 60 : day.getDurationMinutes();
        return Math.max(5, Math.min(120, duration * 2 / 3 * 60 / 90));
    }

    private List<Question> selectWeightedReviewQuestions(List<DiagnosticGroupDto> priorities, Set<Long> excluded, int limit) {
        if (priorities == null || priorities.isEmpty()) {
            return chooseFresh(testQuestionRepository.findAllPublishedLibraryQuestions(TestStatus.PUBLISHED), excluded, limit);
        }
        List<List<Question>> groups = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        List<Question> freshUnion = new ArrayList<>();
        for (DiagnosticGroupDto priority : priorities) {
            List<Question> candidates = testQuestionRepository.findPublishedPracticeQuestions(TestStatus.PUBLISHED,
                priority.getPartNumber(), priority.getQuestionType(), priority.getTopicTag());
            List<Question> distinct = candidates.stream().filter(question -> seen.add(question.getId())).toList();
            groups.add(distinct);
            freshUnion.addAll(distinct.stream().filter(question -> !excluded.contains(question.getId())).toList());
        }
        int target = Math.min(limit, freshUnion.size());
        if (target == 0) {
            List<Question> all = groups.stream().flatMap(List::stream).toList();
            return all.stream().limit(limit).toList();
        }

        double totalWeight = priorities.stream().mapToDouble(this::reviewWeight).sum();
        int[] quota = new int[priorities.size()];
        double[] remainder = new double[priorities.size()];
        int allocated = 0;
        for (int index = 0; index < priorities.size(); index++) {
            double exact = target * reviewWeight(priorities.get(index)) / totalWeight;
            quota[index] = (int) Math.floor(exact);
            remainder[index] = exact - quota[index];
            allocated += quota[index];
        }
        List<Integer> byRemainder = new ArrayList<>();
        for (int index = 0; index < priorities.size(); index++) byRemainder.add(index);
        byRemainder.sort(Comparator.comparingDouble((Integer index) -> remainder[index]).reversed()
            .thenComparingInt(Integer::intValue));
        for (int index = 0; allocated < target; index++, allocated++)
            quota[byRemainder.get(index % byRemainder.size())]++;

        LinkedHashMap<Long, Question> selected = new LinkedHashMap<>();
        for (int index = 0; index < groups.size(); index++) {
            int count = quota[index];
            if (count == 0) continue;
            for (Question question : groups.get(index)) {
                if (excluded.contains(question.getId())) continue;
                if (selected.putIfAbsent(question.getId(), question) == null) count--;
                if (count == 0) break;
            }
        }
        for (List<Question> group : groups) {
            for (Question question : group) {
                if (!excluded.contains(question.getId())) selected.putIfAbsent(question.getId(), question);
                if (selected.size() >= target) break;
            }
            if (selected.size() >= target) break;
        }
        if (selected.size() < limit) {
            for (List<Question> group : groups) {
                for (Question question : group) selected.putIfAbsent(question.getId(), question);
                if (selected.size() >= limit) break;
            }
        }
        return selected.values().stream().limit(limit).toList();
    }

    private double reviewWeight(DiagnosticGroupDto group) {
        int wrongCount = group.getWrongCount() == null ? 0 : group.getWrongCount();
        double wrongRate = group.getWrongRate() == null ? 0.0 : group.getWrongRate();
        return Math.max(1.0, wrongCount) * Math.max(0.01, wrongRate);
    }

    private List<Question> chooseFresh(List<Question> candidates, Set<Long> excluded, int limit) {
        List<Question> fresh = candidates.stream().filter(question -> !excluded.contains(question.getId())).toList();
        List<Question> reused = candidates.stream().filter(question -> excluded.contains(question.getId())).toList();
        List<Question> chosen = new ArrayList<>(limit);
        chosen.addAll(fresh.stream().limit(limit).toList());
        if (chosen.size() < limit) {
            chosen.addAll(reused.stream().limit(limit - chosen.size()).toList());
        }
        return chosen;
    }

    private ToeicTest selectFullTest(Long accountId, List<RemediationPlanDay> days, Integer availableMinutes) {
        List<ToeicTest> published = testRepository.findByStatusAndTestTypeAndIsDeletedFalseOrderByIdAsc(
                TestStatus.PUBLISHED, TestType.FULL_TEST).stream()
            .filter(test -> availableMinutes != null && test.getDurationMinutes() <= availableMinutes)
            .filter(test -> testQuestionRepository.countByTestId(test.getId()) > 0)
            .toList();
        if (published.isEmpty()) throw new AppException(ErrorCode.REMEDIATION_SESSION_UNAVAILABLE);

        List<Long> testIds = published.stream().map(ToeicTest::getId).toList();
        Map<Long, LocalDateTime> lastUsed = new HashMap<>();
        attemptRepository.findByAccountIdAndTestIdInOrderByStartedAtDesc(accountId, testIds)
            .forEach(attempt -> lastUsed.putIfAbsent(attempt.getTest().getId(), attempt.getStartedAt()));
        Set<Long> planTests = days.stream()
            .filter(day -> day.getAttempt() != null && day.getDayType() == RemediationPlanDayType.FULL_TEST)
            .map(day -> day.getAttempt().getTest().getId())
            .collect(Collectors.toSet());
        for (ToeicTest test : published) {
            if (!lastUsed.containsKey(test.getId()) && !planTests.contains(test.getId())) return test;
        }
        return published.stream()
            .min(Comparator.comparing(test -> lastUsed.getOrDefault(test.getId(),
                LocalDateTime.MIN)))
            .orElseThrow(() -> new AppException(ErrorCode.REMEDIATION_SESSION_UNAVAILABLE));
    }

    private static List<Long> parseStoredIds(String value) {
        if (value == null || value.isBlank()) return List.of();
        return Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(id -> !id.isEmpty())
            .map(Long::parseLong)
            .toList();
    }

    private static boolean wasAnswered(ExamAnswer answer) {
        return answer.getSelectedOption() != null && !answer.getSelectedOption().isBlank();
    }

    private PlanSessionStartResponse sessionResponse(Long planId, RemediationPlanDay day,
                                                     AttemptStartResponse attempt) {
        return learningMapper.toSessionStartResponse(planId, day, attempt);
    }

    private RemediationPlanResponse toResponse(RemediationPlan plan, AttemptDiagnosticResponse diagnostic) {
        List<RemediationPlanDayResponse> days = plan.getDays().stream().map(day -> {
            int answered = day.getAnsweredCount() == null ? 0 : day.getAnsweredCount();
            int correct = day.getCorrectCount() == null ? 0 : day.getCorrectCount();
            double accuracy = answered == 0 ? 0.0 : Math.round(correct * 1000.0 / answered) / 10.0;
            return learningMapper.toPlanDayResponse(day, answered, correct, accuracy);
        }).toList();
        RemediationPlanResponse response = learningMapper.toPlanResponse(plan, diagnostic, days);
        response.setWeeklyAvailabilitySlots(availabilityRepository.findByPlan_IdAndIsDeletedFalseOrderByDayOfWeekAscStartTimeAsc(plan.getId())
            .stream().map(slot -> new CreateRemediationPlanRequest.AvailabilitySlotRequest(slot.getDayOfWeek(), slot.getStartTime(), slot.getDurationMinutes())).toList());
        return response;
    }

    private record GroupKey(Short partNumber, String questionType, String topicTag) {
        private static GroupKey of(RemediationPlanDay day) {
            return new GroupKey(day.getFocusPartNumber(), day.getFocusQuestionType(), day.getFocusTopicTag());
        }

        private static GroupKey of(DiagnosticGroupDto group) {
            return new GroupKey(group.getPartNumber(), group.getQuestionType(), group.getTopicTag());
        }
    }
}
