package com.phungvanlong.trektoeic.exam.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.exam.dto.request.SaveProgressRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StartPracticeRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StartTestRequest;
import com.phungvanlong.trektoeic.exam.dto.request.StudentAnswerDto;
import com.phungvanlong.trektoeic.exam.dto.request.SubmitAttemptRequest;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptProgressResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptDiagnosticResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptResultResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptReviewResponse;
import com.phungvanlong.trektoeic.exam.dto.response.AttemptStartResponse;
import com.phungvanlong.trektoeic.exam.dto.response.ExamQuestionItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.MyAttemptItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.ScoreTrendPointResponse;
import com.phungvanlong.trektoeic.exam.dto.response.StudentResultsSummaryResponse;
import com.phungvanlong.trektoeic.exam.dto.response.PartStatDto;
import com.phungvanlong.trektoeic.exam.dto.response.PartDiagnosticDto;
import com.phungvanlong.trektoeic.exam.dto.response.DiagnosticGroupDto;
import com.phungvanlong.trektoeic.exam.dto.response.QuestionReviewItemResponse;
import com.phungvanlong.trektoeic.exam.dto.response.StudentExamTestItemResponse;
import com.phungvanlong.trektoeic.exam.entity.ExamAnswer;
import com.phungvanlong.trektoeic.exam.entity.ExamAttempt;
import com.phungvanlong.trektoeic.exam.enums.AttemptMode;
import com.phungvanlong.trektoeic.exam.enums.AttemptStatus;
import com.phungvanlong.trektoeic.exam.repository.ExamAnswerRepository;
import com.phungvanlong.trektoeic.exam.repository.ExamAttemptRepository;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDay;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayType;
import com.phungvanlong.trektoeic.learning.repository.RemediationPlanDayRepository;
import com.phungvanlong.trektoeic.exam.service.ExamRedisService;
import com.phungvanlong.trektoeic.exam.service.StudentExamService;
import com.phungvanlong.trektoeic.exam.service.ToeicScoreCalculator;
import com.phungvanlong.trektoeic.live.entity.LiveExamSession;
import com.phungvanlong.trektoeic.live.repository.LiveExamSessionRepository;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.TestSeries;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.learning.entity.RemediationPlanDayStatus;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

@Service
@RequiredArgsConstructor
@Slf4j
public class StudentExamServiceImpl implements StudentExamService {

    private final ToeicTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionRepository questionRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamAnswerRepository answerRepository;
    private final AccountRepository accountRepository;
    private final ToeicScoreCalculator scoreCalculator;
    private final ExamRedisService examRedisService;
    private final RemediationPlanDayRepository remediationPlanDayRepository;
    private final LiveExamSessionRepository liveExamSessionRepository;

    private static final String[] PART_NAMES = {
            "",
            "Part 1: Photographs",
            "Part 2: Question - Response",
            "Part 3: Conversations",
            "Part 4: Short Talks",
            "Part 5: Incomplete Sentences",
            "Part 6: Text Completion",
            "Part 7: Reading Comprehension"
    };

    @Override
    @Transactional(readOnly = true)
    public Page<StudentExamTestItemResponse> getAvailableTests(
            String series, String statusFilter, String keyword, Pageable pageable) {

        Long currentUserId = SecurityUtils.getCurrentUserId();

        Specification<ToeicTest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), TestStatus.PUBLISHED));
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (series != null && !series.trim().isEmpty() && !"ALL".equalsIgnoreCase(series)) {
                String raw = series.trim();
                String withSpace = raw.replace("_", " ").toLowerCase();
                String withUnderscore = raw.replace(" ", "_").toLowerCase();
                String rawLower = raw.toLowerCase();

                Join<ToeicTest, TestSeries> tsJoin = root.join("testSeries", JoinType.LEFT);

                predicates.add(cb.or(
                        cb.equal(cb.lower(root.get("series")), rawLower),
                        cb.equal(cb.lower(root.get("series")), withSpace),
                        cb.equal(cb.lower(root.get("series")), withUnderscore),
                        cb.like(cb.lower(root.get("series")), "%" + withSpace + "%"),
                        cb.equal(cb.lower(tsJoin.get("seriesCode")), rawLower),
                        cb.equal(cb.lower(tsJoin.get("seriesCode")), withUnderscore),
                        cb.equal(cb.lower(tsJoin.get("seriesName")), rawLower),
                        cb.equal(cb.lower(tsJoin.get("seriesName")), withSpace)));
            }

            if (keyword != null && !keyword.trim().isEmpty()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("titleVi")), pattern),
                        cb.like(cb.lower(root.get("testCode")), pattern),
                        cb.like(cb.lower(root.get("series")), pattern)));
            }

            // Filter by student attempted / not attempted at SQL level
            if (currentUserId != null && statusFilter != null) {
                if ("ATTEMPTED".equalsIgnoreCase(statusFilter)) {
                    Subquery<Long> subquery = query.subquery(Long.class);
                    Root<ExamAttempt> attemptRoot = subquery.from(ExamAttempt.class);
                    subquery.select(attemptRoot.get("test").get("id"))
                            .where(
                                    cb.equal(attemptRoot.get("account").get("id"), currentUserId),
                                    cb.equal(attemptRoot.get("status"), AttemptStatus.COMPLETED));
                    predicates.add(root.get("id").in(subquery));
                } else if ("NOT_ATTEMPTED".equalsIgnoreCase(statusFilter)) {
                    Subquery<Long> subquery = query.subquery(Long.class);
                    Root<ExamAttempt> attemptRoot = subquery.from(ExamAttempt.class);
                    subquery.select(attemptRoot.get("test").get("id"))
                            .where(
                                    cb.equal(attemptRoot.get("account").get("id"), currentUserId),
                                    cb.equal(attemptRoot.get("status"), AttemptStatus.COMPLETED));
                    predicates.add(cb.not(root.get("id").in(subquery)));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ToeicTest> testPage = testRepository.findAll(spec, pageable);
        List<StudentExamTestItemResponse> items = mapToStudentTestItemsBatch(testPage.getContent(), currentUserId);

        return new PageImpl<>(items, pageable, testPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public StudentExamTestItemResponse getTestOverview(Long testId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ToeicTest test = testRepository.findById(testId)
                .filter(t -> !t.isDeleted() && t.getStatus() == TestStatus.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        return mapToStudentTestItem(test, currentUserId);
    }

    @Override
    @Transactional
    public AttemptStartResponse startExamAttempt(Long testId) {
        return startExamAttempt(testId, null);
    }

    @Override
    @Transactional
    public AttemptStartResponse startExamAttempt(Long testId, StartTestRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Account account = getAccount(currentUserId);

        ToeicTest test = testRepository.findById(testId)
                .filter(t -> !t.isDeleted() && t.getStatus() == TestStatus.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        // Nếu người dùng chọn luyện theo từng Part
        if (request != null && request.getMode() == AttemptMode.PRACTICE_PART && request.getParts() != null
                && !request.getParts().isEmpty()) {
            Set<Integer> partSet = new HashSet<>(request.getParts());
            List<TestQuestion> allQuestions = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
            List<TestQuestion> filteredQuestions = allQuestions.stream()
                    .filter(tq -> partSet.contains((int) tq.getQuestion().getPartNumber()))
                    .collect(Collectors.toList());

            if (filteredQuestions.isEmpty()) {
                throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
            }

            // Tính thời gian dựa trên các Part đã chọn (ước tính trung bình ~60s mỗi câu,
            // tối thiểu 300s)
            int durationSeconds = Math.max(300, filteredQuestions.size() * 60);

            String questionIdsJson = filteredQuestions.stream()
                    .map(tq -> String.valueOf(tq.getQuestion().getId()))
                    .collect(Collectors.joining(","));

            ExamAttempt partAttempt = ExamAttempt.builder()
                    .account(account)
                    .test(test)
                    .mode(AttemptMode.PRACTICE_PART)
                    .practiceQuestionIds(questionIdsJson)
                    .startedAt(LocalDateTime.now())
                    .status(AttemptStatus.IN_PROGRESS)
                    .build();
            partAttempt = attemptRepository.save(partAttempt);

            List<ExamQuestionItemResponse> questionResponses = filteredQuestions.stream()
                    .map(this::mapToExamQuestionItem)
                    .collect(Collectors.toList());

            examRedisService.saveProgress(partAttempt.getId(), Collections.emptyList());

            String partsLabel = request.getParts().stream().sorted().map(p -> "Part " + p)
                    .collect(Collectors.joining(", "));

            return AttemptStartResponse.builder()
                    .attemptId(partAttempt.getId())
                    .testId(test.getId())
                    .testCode(test.getTestCode())
                    .testTitle(test.getTitle() + " (" + partsLabel + ")")
                    .mode(AttemptMode.PRACTICE_PART)
                    .durationSeconds(durationSeconds)
                    .remainingSeconds(durationSeconds)
                    .startedAt(partAttempt.getStartedAt())
                    .totalQuestions(questionResponses.size())
                    .questions(questionResponses)
                    .build();
        }

        // Kiểm tra xem học viên có phiên làm bài IN_PROGRESS còn hạn không (chế độ
        // FULL_TEST)
        Optional<ExamAttempt> existingAttemptOpt = attemptRepository.findFirstByAccountIdAndTestIdAndStatusAndMode(
                currentUserId, testId, AttemptStatus.IN_PROGRESS, AttemptMode.FULL_TEST);

        int durationSeconds = (test.getDurationMinutes() != null ? test.getDurationMinutes() : 120) * 60;

        if (existingAttemptOpt.isPresent()) {
            ExamAttempt existing = existingAttemptOpt.get();
            long elapsedSeconds = Duration.between(existing.getStartedAt(), LocalDateTime.now()).getSeconds();
            if (elapsedSeconds < durationSeconds) {
                // Tiếp tục phiên cũ còn hiệu lực
                int remainingSeconds = (int) Math.max(0, durationSeconds - elapsedSeconds);
                List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
                List<ExamQuestionItemResponse> questionResponses = testQuestions.stream()
                        .map(this::mapToExamQuestionItem)
                        .collect(Collectors.toList());

                return AttemptStartResponse.builder()
                        .attemptId(existing.getId())
                        .testId(test.getId())
                        .testCode(test.getTestCode())
                        .testTitle(test.getTitle())
                        .mode(existing.getMode())
                        .durationSeconds(durationSeconds)
                        .remainingSeconds(remainingSeconds)
                        .startedAt(existing.getStartedAt())
                        .totalQuestions(questionResponses.size())
                        .questions(questionResponses)
                        .build();
            } else {
                // Phiên cũ đã hết giờ, chuyển sang ABANDONED
                existing.setStatus(AttemptStatus.ABANDONED);
                existing.setSubmittedAt(LocalDateTime.now());
                attemptRepository.save(existing);
            }
        }

        // Tạo phiên làm bài mới
        ExamAttempt newAttempt = ExamAttempt.builder()
                .account(account)
                .test(test)
                .mode(AttemptMode.FULL_TEST)
                .startedAt(LocalDateTime.now())
                .status(AttemptStatus.IN_PROGRESS)
                .build();
        newAttempt = attemptRepository.save(newAttempt);

        List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
        List<ExamQuestionItemResponse> questionResponses = testQuestions.stream()
                .map(this::mapToExamQuestionItem)
                .collect(Collectors.toList());

        // Khởi tạo Redis cache rỗng cho attempt
        examRedisService.saveProgress(newAttempt.getId(), Collections.emptyList());

        return AttemptStartResponse.builder()
                .attemptId(newAttempt.getId())
                .testId(test.getId())
                .testCode(test.getTestCode())
                .testTitle(test.getTitle())
                .mode(AttemptMode.FULL_TEST)
                .durationSeconds(durationSeconds)
                .remainingSeconds(durationSeconds)
                .startedAt(newAttempt.getStartedAt())
                .totalQuestions(questionResponses.size())
                .questions(questionResponses)
                .build();
    }

    @Override
    @Transactional
    public AttemptStartResponse startLiveExamAttempt(LiveExamSession session) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Account account = getAccount(currentUserId);
        if (Objects.equals(session.getCreatedBy(), currentUserId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }
        if (!"ACTIVE".equals(session.getStatus()) || !LocalDateTime.now().isBefore(session.getDeadlineAt())) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_IN_PROGRESS);
        }

        Optional<ExamAttempt> existing = attemptRepository.findByLiveExamSessionIdAndAccountId(session.getId(), currentUserId);
        if (existing.isPresent()) {
            if (existing.get().getStatus() != AttemptStatus.IN_PROGRESS) {
                throw new AppException(ErrorCode.ATTEMPT_NOT_IN_PROGRESS);
            }
            return getInProgressAttemptStart(existing.get().getId());
        }

        ToeicTest test = testRepository.findById(session.getTestId())
                .filter(t -> !t.isDeleted() && t.getStatus() == TestStatus.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
        List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(test.getId());
        Set<Integer> selectedParts = session.getParts() == null || session.getParts().isBlank()
                ? Collections.emptySet()
                : Arrays.stream(session.getParts().split(",")).map(Integer::parseInt).collect(Collectors.toSet());
        List<TestQuestion> questions = session.getMode() == AttemptMode.PRACTICE_PART
                ? testQuestions.stream().filter(tq -> selectedParts.contains((int) tq.getQuestion().getPartNumber())).toList()
                : testQuestions;
        if (questions.isEmpty()) {
            throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
        }

        int durationSeconds = (int) Duration.between(session.getStartedAt(), session.getDeadlineAt()).getSeconds();
        String questionIds = session.getMode() == AttemptMode.PRACTICE_PART
                ? questions.stream().map(tq -> String.valueOf(tq.getQuestion().getId())).collect(Collectors.joining(","))
                : null;
        ExamAttempt attempt = attemptRepository.save(ExamAttempt.builder()
                .account(account)
                .test(test)
                .mode(session.getMode())
                .practiceQuestionIds(questionIds)
                .liveExamSessionId(session.getId())
                .startedAt(session.getStartedAt())
                .status(AttemptStatus.IN_PROGRESS)
                .build());
        examRedisService.saveProgress(attempt.getId(), Collections.emptyList());

        int remaining = (int) Math.max(0, Duration.between(LocalDateTime.now(), session.getDeadlineAt()).getSeconds());
        return AttemptStartResponse.builder()
                .attemptId(attempt.getId())
                .testId(test.getId())
                .testCode(test.getTestCode())
                .testTitle(test.getTitle())
                .mode(session.getMode())
                .durationSeconds(durationSeconds)
                .remainingSeconds(remaining)
                .startedAt(session.getStartedAt())
                .totalQuestions(questions.size())
                .questions(questions.stream().map(this::mapToExamQuestionItem).toList())
                .build();
    }

    @Override
    @Transactional
    public AttemptStartResponse startPracticeAttempt(StartPracticeRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        Account account = getAccount(currentUserId);

        ToeicTest test = testRepository.findById(request.getTestId())
                .filter(t -> !t.isDeleted() && t.getStatus() == TestStatus.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        Set<Long> targetQIds = new HashSet<>(request.getQuestionIds());
        List<TestQuestion> testQuestions = testQuestionRepository
                .findByTestIdOrderByDisplayOrderAsc(request.getTestId())
                .stream()
                .filter(tq -> targetQIds.contains(tq.getQuestion().getId()))
                .collect(Collectors.toList());

        if (testQuestions.isEmpty()) {
            throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
        }

        // Thời gian làm bài cho phần luyện lại: 1.5 phút mỗi câu (tối thiểu 5 phút)
        int durationSeconds = Math.max(300, testQuestions.size() * 90);

        String questionIdsJson = request.getQuestionIds().stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        ExamAttempt practiceAttempt = ExamAttempt.builder()
                .account(account)
                .test(test)
                .mode(AttemptMode.PRACTICE_WRONG)
                .practiceQuestionIds(questionIdsJson)
                .startedAt(LocalDateTime.now())
                .status(AttemptStatus.IN_PROGRESS)
                .build();
        practiceAttempt = attemptRepository.save(practiceAttempt);

        List<ExamQuestionItemResponse> questionResponses = testQuestions.stream()
                .map(this::mapToExamQuestionItem)
                .collect(Collectors.toList());

        examRedisService.saveProgress(practiceAttempt.getId(), Collections.emptyList());

        return AttemptStartResponse.builder()
                .attemptId(practiceAttempt.getId())
                .testId(test.getId())
                .testCode(test.getTestCode())
                .testTitle(test.getTitle() + " (Luyện lại câu sai)")
                .mode(AttemptMode.PRACTICE_WRONG)
                .durationSeconds(durationSeconds)
                .remainingSeconds(durationSeconds)
                .startedAt(practiceAttempt.getStartedAt())
                .totalQuestions(questionResponses.size())
                .questions(questionResponses)
                .build();
    }

    @Override
    @Transactional
    public AttemptStartResponse startRemediationPractice(Long planId, Long dayId, List<Long> questionIds) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        RemediationPlanDay day = getOwnedRemediationDay(planId, dayId, currentUserId);
        if (day.getDayType() != RemediationPlanDayType.STUDY || day.getAttempt() != null
                || questionIds == null || questionIds.isEmpty() || questionIds.size() > 10
                || new HashSet<>(questionIds).size() != questionIds.size()) {
            throw new AppException(ErrorCode.REMEDIATION_DAY_NOT_AVAILABLE);
        }

        List<Question> eligible = day.getFocusPartNumber() == null
                ? testQuestionRepository.findAllPublishedLibraryQuestions(TestStatus.PUBLISHED)
                : testQuestionRepository.findPublishedPracticeQuestions(TestStatus.PUBLISHED,
                        day.getFocusPartNumber(), day.getFocusQuestionType(), day.getFocusTopicTag());
        Set<Long> eligibleIds = eligible.stream().map(Question::getId).collect(Collectors.toSet());
        if (!eligibleIds.containsAll(questionIds)) {
            throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
        }
        Map<Long, Question> byId = questionRepository.findAllById(questionIds).stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        if (byId.size() != questionIds.size()) {
            throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
        }
        List<Question> questions = questionIds.stream().map(byId::get).toList();
        ToeicTest baselineTest = day.getPlan().getBaselineAttempt().getTest();
        Account account = getAccount(currentUserId);
        String storedIds = questionIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        ExamAttempt attempt = attemptRepository.save(ExamAttempt.builder()
                .account(account)
                .test(baselineTest)
                .mode(AttemptMode.PRACTICE_REMEDIATION)
                .practiceQuestionIds(storedIds)
                .startedAt(LocalDateTime.now())
                .status(AttemptStatus.IN_PROGRESS)
                .build());

        examRedisService.saveProgress(attempt.getId(), Collections.emptyList());
        int durationSeconds = Math.max(300, questions.size() * 90);
        return AttemptStartResponse.builder()
                .attemptId(attempt.getId())
                .testId(baselineTest.getId())
                .testCode(baselineTest.getTestCode())
                .testTitle(baselineTest.getTitle() + " (Lộ trình - Ngày " + day.getDayNumber() + ")")
                .mode(attempt.getMode())
                .durationSeconds(durationSeconds)
                .remainingSeconds(durationSeconds)
                .startedAt(attempt.getStartedAt())
                .totalQuestions(questions.size())
                .questions(mapToExamQuestionItems(questions))
                .build();
    }

    @Override
    @Transactional
    public AttemptStartResponse startRemediationFullTest(Long planId, Long dayId, Long testId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        RemediationPlanDay day = getOwnedRemediationDay(planId, dayId, currentUserId);
        if (day.getDayType() != RemediationPlanDayType.FULL_TEST || day.getAttempt() != null) {
            throw new AppException(ErrorCode.REMEDIATION_DAY_NOT_AVAILABLE);
        }
        ToeicTest test = testRepository.findById(testId)
                .filter(candidate -> !candidate.isDeleted() && candidate.getStatus() == TestStatus.PUBLISHED
                        && candidate.getTestType() == TestType.FULL_TEST)
                .orElseThrow(() -> new AppException(ErrorCode.REMEDIATION_SESSION_UNAVAILABLE));
        List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
        if (testQuestions.isEmpty()) {
            throw new AppException(ErrorCode.REMEDIATION_SESSION_UNAVAILABLE);
        }
        int durationSeconds = (test.getDurationMinutes() == null ? 120 : test.getDurationMinutes()) * 60;
        ExamAttempt attempt = attemptRepository.save(ExamAttempt.builder()
                .account(getAccount(currentUserId))
                .test(test)
                .mode(AttemptMode.FULL_TEST)
                .startedAt(LocalDateTime.now())
                .status(AttemptStatus.IN_PROGRESS)
                .build());
        examRedisService.saveProgress(attempt.getId(), Collections.emptyList());
        List<ExamQuestionItemResponse> questionResponses = testQuestions.stream()
                .map(this::mapToExamQuestionItem).toList();
        return AttemptStartResponse.builder()
                .attemptId(attempt.getId())
                .testId(test.getId())
                .testCode(test.getTestCode())
                .testTitle(test.getTitle() + " (Lộ trình - Ngày " + day.getDayNumber() + ")")
                .mode(AttemptMode.FULL_TEST)
                .durationSeconds(durationSeconds)
                .remainingSeconds(durationSeconds)
                .startedAt(attempt.getStartedAt())
                .totalQuestions(questionResponses.size())
                .questions(questionResponses)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptStartResponse getInProgressAttemptStart(Long attemptId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ExamAttempt attempt = getAttemptAndVerifyOwnership(attemptId, currentUserId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_IN_PROGRESS);
        }
        int durationSeconds = durationSeconds(attempt);
        int remainingSeconds = (int) Math.max(0,
                durationSeconds - Duration.between(attempt.getStartedAt(), LocalDateTime.now()).getSeconds());
        List<Question> questions = getQuestionsForAttempt(attempt);
        return AttemptStartResponse.builder()
                .attemptId(attempt.getId())
                .testId(attempt.getTest().getId())
                .testCode(attempt.getTest().getTestCode())
                .testTitle(attempt.getTest().getTitle())
                .mode(attempt.getMode())
                .durationSeconds(durationSeconds)
                .remainingSeconds(remainingSeconds)
                .startedAt(attempt.getStartedAt())
                .totalQuestions(questions.size())
                .questions(mapToExamQuestionItems(questions))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptProgressResponse resumeAttempt(Long attemptId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ExamAttempt attempt = getAttemptAndVerifyOwnership(attemptId, currentUserId);

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_IN_PROGRESS);
        }

        ToeicTest test = attempt.getTest();
        int durationSeconds;
        if ((attempt.getMode() == AttemptMode.PRACTICE_WRONG || attempt.getMode() == AttemptMode.PRACTICE_PART
                || attempt.getMode() == AttemptMode.PRACTICE_REMEDIATION)
                && attempt.getPracticeQuestionIds() != null) {
            int qCount = attempt.getPracticeQuestionIds().split(",").length;
            int perQuestionSeconds = (attempt.getMode() == AttemptMode.PRACTICE_PART) ? 60 : 90;
            durationSeconds = Math.max(300, qCount * perQuestionSeconds);
        } else {
            durationSeconds = (test.getDurationMinutes() != null ? test.getDurationMinutes() : 120) * 60;
        }

        long elapsedSeconds = Duration.between(attempt.getStartedAt(), LocalDateTime.now()).getSeconds();
        int remainingSeconds = (int) Math.max(0, durationSeconds - elapsedSeconds);

        List<StudentAnswerDto> answers = examRedisService.getProgress(attemptId);

        // Nạp danh sách câu hỏi chính xác cho attempt này
        List<ExamQuestionItemResponse> questionResponses;
        if (attempt.getMode() == AttemptMode.PRACTICE_REMEDIATION) {
            questionResponses = mapToExamQuestionItems(getQuestionsForAttempt(attempt));
        } else {
            List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(test.getId());
            if ((attempt.getMode() == AttemptMode.PRACTICE_WRONG || attempt.getMode() == AttemptMode.PRACTICE_PART)
                && attempt.getPracticeQuestionIds() != null) {
                Set<Long> practiceQIds = parseQuestionIds(attempt.getPracticeQuestionIds()).stream()
                        .collect(Collectors.toSet());
                testQuestions = testQuestions.stream()
                        .filter(tq -> practiceQIds.contains(tq.getQuestion().getId()))
                        .collect(Collectors.toList());
            }
            questionResponses = testQuestions.stream().map(this::mapToExamQuestionItem).toList();
        }

        return AttemptProgressResponse.builder()
                .attemptId(attempt.getId())
                .testId(test.getId())
                .testCode(test.getTestCode())
                .testTitle(test.getTitle())
                .mode(attempt.getMode())
                .remainingSeconds(remainingSeconds)
                .startedAt(attempt.getStartedAt())
                .answers(answers)
                .questions(questionResponses)
                .build();
    }

    @Override
    public void saveProgress(Long attemptId, SaveProgressRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ExamAttempt attempt = getAttemptAndVerifyOwnership(attemptId, currentUserId);

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_IN_PROGRESS);
        }

        verifyLiveAttemptHasTime(attempt);

        if (request != null && request.getAnswers() != null) {
            examRedisService.saveProgress(attemptId, request.getAnswers());
        }
    }

    @Override
    @Transactional
    public AttemptResultResponse submitAttempt(Long attemptId, SubmitAttemptRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ExamAttempt attempt = getAttemptAndVerifyOwnership(attemptId, currentUserId);

        // Idempotency: nếu đã nộp bài trước đó, trả luôn kết quả
        if (attempt.getStatus() == AttemptStatus.COMPLETED) {
            return getAttemptResult(attemptId);
        }

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_IN_PROGRESS);
        }

        boolean liveDeadlinePassed = isLiveAttemptDeadlinePassed(attempt);

        // Lấy danh sách đáp án từ client hoặc fallback sang Redis
        List<StudentAnswerDto> submittedAnswers = !liveDeadlinePassed && request != null && request.getAnswers() != null
                        && !request.getAnswers().isEmpty()
                        ? request.getAnswers()
                        : examRedisService.getProgress(attemptId);

        Map<Long, StudentAnswerDto> answerMap = (submittedAnswers != null)
                ? submittedAnswers.stream()
                        .filter(a -> a.getQuestionId() != null)
                        .collect(Collectors.toMap(StudentAnswerDto::getQuestionId, Function.identity(), (a, b) -> b))
                : Collections.emptyMap();

        // Lấy danh sách câu hỏi cần chấm
        List<Question> questionsToGrade = getQuestionsForAttempt(attempt);

        int listeningCorrect = 0;
        int readingCorrect = 0;
        List<ExamAnswer> answerEntities = new ArrayList<>();

        for (Question q : questionsToGrade) {
            StudentAnswerDto userAns = answerMap.get(q.getId());
            String selected = userAns != null ? userAns.getOption() : null;
            boolean flagged = userAns != null && Boolean.TRUE.equals(userAns.getFlagged());

            String expected = q.getCorrectOption() != null ? q.getCorrectOption().trim() : "";
            boolean isCorrect = selected != null && selected.trim().equalsIgnoreCase(expected);

            if (isCorrect) {
                if (q.getPartNumber() <= 4) {
                    listeningCorrect++;
                } else {
                    readingCorrect++;
                }
            }

            answerEntities.add(ExamAnswer.builder()
                    .attempt(attempt)
                    .question(q)
                    .selectedOption(selected != null ? selected.trim().toUpperCase() : null)
                    .isCorrect(isCorrect)
                    .isFlagged(flagged)
                    .answeredAt(LocalDateTime.now())
                    .build());
        }

        // Xóa đáp án cũ (nếu có) và lưu toàn bộ đáp án mới
        answerRepository.deleteByAttemptId(attemptId);
        answerRepository.saveAll(answerEntities);

        // Tính điểm theo thang điểm TOEIC chuẩn
        ToeicScoreCalculator.ScoreResult scores = scoreCalculator.calculate(listeningCorrect, readingCorrect);
        LocalDateTime submittedAt = LocalDateTime.now();
        if (attempt.getLiveExamSessionId() != null) {
            LocalDateTime deadline = liveExamSessionRepository.findById(attempt.getLiveExamSessionId())
                    .map(session -> session.getDeadlineAt()).orElse(submittedAt);
            if (submittedAt.isAfter(deadline)) submittedAt = deadline;
        }
        int timeSpentSeconds = (int) Math.max(0,
                Duration.between(attempt.getStartedAt(), submittedAt).getSeconds());

        attempt.setSubmittedAt(LocalDateTime.now());
        attempt.setTimeSpentSeconds(timeSpentSeconds);
        attempt.setListeningCorrect(listeningCorrect);
        attempt.setReadingCorrect(readingCorrect);
        attempt.setListeningScore(scores.getListeningScore());
        attempt.setReadingScore(scores.getReadingScore());
        attempt.setTotalScore(scores.getTotalScore());
        attempt.setStatus(AttemptStatus.COMPLETED);
        attemptRepository.save(attempt);

        // Dọn dẹp cache Redis
        examRedisService.deleteProgress(attemptId);

        return getAttemptResult(attemptId);
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptResultResponse getAttemptResult(Long attemptId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ExamAttempt attempt = getAttemptAndVerifyOwnership(attemptId, currentUserId);

        List<ExamAnswer> answers = answerRepository.findByAttemptId(attemptId);
        int totalQuestions = answers.size();
        int totalCorrect = (int) answers.stream().filter(ExamAnswer::getIsCorrect).count();
        double accuracy = totalQuestions > 0 ? (totalCorrect * 100.0 / totalQuestions) : 0.0;

        // Phân nhóm câu theo Part 1 - 7
        Map<Short, List<ExamAnswer>> answersByPart = answers.stream()
                .collect(Collectors.groupingBy(a -> a.getQuestion().getPartNumber()));

        List<PartStatDto> partStats = new ArrayList<>();
        for (short p = 1; p <= 7; p++) {
            List<ExamAnswer> partAnswers = answersByPart.getOrDefault(p, Collections.emptyList());
            int pTotal = partAnswers.size();
            int pCorrect = (int) partAnswers.stream().filter(ExamAnswer::getIsCorrect).count();
            int pUnattempted = (int) partAnswers.stream().filter(a -> a.getSelectedOption() == null).count();
            int pWrong = pTotal - pCorrect - pUnattempted;
            double pAccuracy = pTotal > 0 ? (pCorrect * 100.0 / pTotal) : 0.0;

            partStats.add(PartStatDto.builder()
                    .partNumber(p)
                    .partName(p <= 7 ? PART_NAMES[p] : "Part " + p)
                    .section(p <= 4 ? "LISTENING" : "READING")
                    .totalQuestions(pTotal)
                    .correctCount(pCorrect)
                    .wrongCount(pWrong)
                    .unattemptedCount(pUnattempted)
                    .accuracyPercentage(Math.round(pAccuracy * 10.0) / 10.0)
                    .build());
        }

        return AttemptResultResponse.builder()
                .attemptId(attempt.getId())
                .testId(attempt.getTest().getId())
                .testCode(attempt.getTest().getTestCode())
                .testTitle(attempt.getTest().getTitle())
                .mode(attempt.getMode())
                .status(attempt.getStatus())
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .timeSpentSeconds(attempt.getTimeSpentSeconds() != null ? attempt.getTimeSpentSeconds() : 0)
                .totalQuestions(totalQuestions)
                .totalCorrect(totalCorrect)
                .listeningCorrect(attempt.getListeningCorrect() != null ? attempt.getListeningCorrect() : 0)
                .readingCorrect(attempt.getReadingCorrect() != null ? attempt.getReadingCorrect() : 0)
                .listeningScore(attempt.getListeningScore() != null ? attempt.getListeningScore() : 5)
                .readingScore(attempt.getReadingScore() != null ? attempt.getReadingScore() : 5)
                .totalScore(attempt.getTotalScore() != null ? attempt.getTotalScore() : 10)
                .overallAccuracyPercentage(Math.round(accuracy * 10.0) / 10.0)
                .partStats(partStats)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptDiagnosticResponse getAttemptDiagnostic(Long attemptId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ExamAttempt attempt = getAttemptAndVerifyOwnership(attemptId, currentUserId);
        if (attempt.getStatus() != AttemptStatus.COMPLETED) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_COMPLETED);
        }

        Map<Short, PartDiagnosticDto> parts = new HashMap<>();
        for (short partNumber = 1; partNumber <= 7; partNumber++) {
            parts.put(partNumber, PartDiagnosticDto.builder()
                    .partNumber(partNumber)
                    .partName(PART_NAMES[partNumber])
                    .section(partNumber <= 4 ? "LISTENING" : "READING")
                    .totalQuestions(0)
                    .answeredCount(0)
                    .correctCount(0)
                    .wrongCount(0)
                    .unattemptedCount(0)
                    .wrongRate(0.0)
                    .accuracyPercentage(0.0)
                    .build());
        }

        Map<String, DiagnosticGroupDto> groups = new HashMap<>();
        for (ExamAnswer answer : answerRepository.findByAttemptId(attemptId)) {
            Question question = answer.getQuestion();
            short partNumber = question.getPartNumber();
            PartDiagnosticDto part = parts.computeIfAbsent(partNumber, number -> PartDiagnosticDto.builder()
                    .partNumber(number)
                    .partName(number >= 1 && number < PART_NAMES.length ? PART_NAMES[number] : "Part " + number)
                    .section(number <= 4 ? "LISTENING" : "READING")
                    .totalQuestions(0).answeredCount(0).correctCount(0).wrongCount(0).unattemptedCount(0)
                    .wrongRate(0.0).accuracyPercentage(0.0).build());
            part.setTotalQuestions(part.getTotalQuestions() + 1);

            String questionType = cleanDiagnosticLabel(question.getQuestionType());
            String topicTag = cleanDiagnosticLabel(question.getTopicTag());
            String key = partNumber + "|" + normalizeDiagnosticLabel(questionType)
                    + "|" + normalizeDiagnosticLabel(topicTag);
            DiagnosticGroupDto group = groups.computeIfAbsent(key, ignored -> DiagnosticGroupDto.builder()
                    .partNumber(partNumber)
                    .questionType(questionType)
                    .topicTag(topicTag)
                    .label(questionType == null && topicTag == null ? "Chưa phân loại"
                            : questionType != null && topicTag != null ? questionType + " · " + topicTag
                            : questionType != null ? questionType : topicTag)
                    .totalCount(0)
                    .answeredCount(0)
                    .wrongCount(0)
                    .unattemptedCount(0)
                    .wrongRate(0.0)
                    .build());
            group.setTotalCount(group.getTotalCount() + 1);

            String selectedOption = answer.getSelectedOption();
            if (selectedOption == null || selectedOption.isBlank()) {
                part.setUnattemptedCount(part.getUnattemptedCount() + 1);
                group.setUnattemptedCount(group.getUnattemptedCount() + 1);
                continue;
            }

            part.setAnsweredCount(part.getAnsweredCount() + 1);
            group.setAnsweredCount(group.getAnsweredCount() + 1);
            if (Boolean.TRUE.equals(answer.getIsCorrect())) {
                part.setCorrectCount(part.getCorrectCount() + 1);
            } else {
                part.setWrongCount(part.getWrongCount() + 1);
                group.setWrongCount(group.getWrongCount() + 1);
            }
        }

        parts.values().forEach(part -> {
            part.setWrongRate(percentage(part.getWrongCount(), part.getAnsweredCount()));
            part.setAccuracyPercentage(percentage(part.getCorrectCount(), part.getAnsweredCount()));
        });
        List<DiagnosticGroupDto> wrongGroups = groups.values().stream()
                .filter(group -> group.getWrongCount() > 0)
                .peek(group -> group.setWrongRate(percentage(group.getWrongCount(), group.getAnsweredCount())))
                .sorted(Comparator.comparing(DiagnosticGroupDto::getWrongRate).reversed()
                        .thenComparing(DiagnosticGroupDto::getWrongCount, Comparator.reverseOrder())
                        .thenComparing(DiagnosticGroupDto::getPartNumber))
                .toList();
        List<DiagnosticGroupDto> questionTypeGroups = groups.values().stream()
                .filter(group -> group.getWrongCount() > 0 || group.getUnattemptedCount() > 0)
                .peek(group -> group.setWrongRate(percentage(group.getWrongCount(), group.getAnsweredCount())))
                .sorted(Comparator.comparingInt((DiagnosticGroupDto group) -> group.getWrongCount() + group.getUnattemptedCount()).reversed()
                        .thenComparing(DiagnosticGroupDto::getPartNumber)
                        .thenComparing(DiagnosticGroupDto::getLabel, String.CASE_INSENSITIVE_ORDER))
                .toList();

        return AttemptDiagnosticResponse.builder()
                .attemptId(attempt.getId())
                .parts(parts.values().stream().sorted(Comparator.comparing(PartDiagnosticDto::getPartNumber)).toList())
                .wrongGroups(wrongGroups)
                .questionTypeGroups(questionTypeGroups)
                .build();
    }

    private static String cleanDiagnosticLabel(String label) {
        if (label == null || label.isBlank()) return null;
        return label.trim().replaceAll("\\s+", " ");
    }

    private static String normalizeDiagnosticLabel(String label) {
        return label == null ? "" : label.toLowerCase(Locale.ROOT);
    }

    private static double percentage(int numerator, int denominator) {
        return denominator == 0 ? 0.0 : Math.round(numerator * 1000.0 / denominator) / 10.0;
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptReviewResponse getAttemptReview(Long attemptId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        ExamAttempt attempt = getAttemptAndVerifyOwnership(attemptId, currentUserId);

        if (attempt.getStatus() != AttemptStatus.COMPLETED) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_COMPLETED);
        }

        List<ExamAnswer> answers = answerRepository.findByAttemptId(attemptId);
        Map<Long, Integer> displayOrderMap;
        if (attempt.getMode() == AttemptMode.PRACTICE_REMEDIATION) {
            List<Long> orderedIds = parseQuestionIds(attempt.getPracticeQuestionIds());
            Map<Long, Integer> positions = new HashMap<>();
            for (int index = 0; index < orderedIds.size(); index++) {
                positions.put(orderedIds.get(index), index + 1);
            }
            displayOrderMap = positions;
        } else {
            List<TestQuestion> testQuestions = testQuestionRepository
                    .findByTestIdOrderByDisplayOrderAsc(attempt.getTest().getId());
            displayOrderMap = testQuestions.stream()
                    .collect(Collectors.toMap(tq -> tq.getQuestion().getId(), tq -> (int) tq.getDisplayOrder(),
                            (a, b) -> a));
        }

        List<QuestionReviewItemResponse> reviewQuestions = answers.stream()
                .sorted(Comparator.comparingInt(a -> displayOrderMap.getOrDefault(a.getQuestion().getId(), 0)))
                .map(a -> {
                    Question q = a.getQuestion();
                    QuestionPassage p = q.getPassage();
                    return QuestionReviewItemResponse.builder()
                            .questionId(q.getId())
                            .displayOrder(displayOrderMap.getOrDefault(q.getId(), 0))
                            .section(q.getPartNumber() <= 4 ? "LISTENING" : "READING")
                            .partNumber(q.getPartNumber())
                            .questionNumberInPart(q.getQuestionNumberInPart())
                            .questionText(q.getQuestionText())
                            .audioUrl(q.getAudioUrl())
                            .imageUrl(q.getImageUrl())
                            .optionA(q.getOptionA())
                            .optionB(q.getOptionB())
                            .optionC(q.getOptionC())
                            .optionD(q.getOptionD())
                            .correctOption(q.getCorrectOption())
                            .selectedOption(a.getSelectedOption())
                            .isCorrect(a.getIsCorrect())
                            .isFlagged(a.getIsFlagged())
                            .explanation(q.getExplanation())
                            .transcript(q.getTranscript())
                            .questionType(q.getQuestionType())
                            .topicTag(q.getTopicTag())
                            .passageId(p != null ? p.getId() : null)
                            .passageCode(p != null ? p.getPassageCode() : null)
                            .passageTitle(p != null ? p.getPassageTitle() : null)
                            .passageText(p != null ? p.getPassageText() : null)
                            .passageAudioUrl(p != null ? p.getAudioUrl() : null)
                            .passageImageUrls(p != null ? p.getImageUrls() : null)
                            .passageType(p != null ? p.getPassageType() : null)
                            .build();
                })
                .collect(Collectors.toList());

        return AttemptReviewResponse.builder()
                .attemptId(attempt.getId())
                .testId(attempt.getTest().getId())
                .testCode(attempt.getTest().getTestCode())
                .testTitle(attempt.getTest().getTitle())
                .mode(attempt.getMode())
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .timeSpentSeconds(attempt.getTimeSpentSeconds())
                .listeningScore(attempt.getListeningScore())
                .readingScore(attempt.getReadingScore())
                .totalScore(attempt.getTotalScore())
                .questions(reviewQuestions)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MyAttemptItemResponse> getMyAttempts(Pageable pageable) {
        return getMyAttempts(pageable, null, null, null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MyAttemptItemResponse> getMyAttempts(Pageable pageable, String category, LocalDate fromDate, LocalDate toDate, String keyword) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        LocalDateTime from = fromDate == null ? LocalDateTime.of(1900, 1, 1, 0, 0) : fromDate.atStartOfDay();
        LocalDateTime toExclusive = toDate == null ? LocalDateTime.of(9999, 12, 31, 0, 0) : toDate.plusDays(1).atStartOfDay();
        String normalizedCategory = category == null || category.isBlank() ? "ALL" : category.trim().toUpperCase(Locale.ROOT);
        String normalizedKeyword = keyword == null || keyword.isBlank() ? "" : keyword.trim();
        Page<ExamAttempt> attemptPage = attemptRepository.findHistoryByAccountId(
                currentUserId, AttemptStatus.COMPLETED, normalizedCategory, from, toExclusive, normalizedKeyword, pageable);
        return attemptPage.map(this::toMyAttemptItemResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResultsSummaryResponse getMyResultsSummary() {
        Long accountId = SecurityUtils.getCurrentUserId();
        AttemptStatus completed = AttemptStatus.COMPLETED;
        AttemptMode fullTest = AttemptMode.FULL_TEST;

        ExamAttempt latest = attemptRepository.findFirstByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtDesc(accountId, completed, fullTest).orElse(null);
        ExamAttempt first = attemptRepository.findFirstByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtAsc(accountId, completed, fullTest).orElse(null);
        ExamAttempt best = attemptRepository.findFirstByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderByTotalScoreDesc(accountId, completed, fullTest).orElse(null);
        List<ScoreTrendPointResponse> trend = attemptRepository.findTop10ByAccount_IdAndStatusAndModeAndTotalScoreNotNullOrderBySubmittedAtDesc(accountId, completed, fullTest)
                .stream()
                .sorted(Comparator.comparing(ExamAttempt::getSubmittedAt, Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(attempt -> ScoreTrendPointResponse.builder()
                        .submittedAt(attempt.getSubmittedAt())
                        .testTitle(attempt.getTest().getTitle())
                        .totalScore(attempt.getTotalScore())
                        .build())
                .toList();

        Integer improvement = latest != null && first != null && latest.getTotalScore() != null && first.getTotalScore() != null
                ? latest.getTotalScore() - first.getTotalScore() : null;
        return StudentResultsSummaryResponse.builder()
                .totalAttempts(attemptRepository.countByAccount_IdAndStatus(accountId, completed))
                .highestScore(best == null ? null : best.getTotalScore())
                .latestScore(latest == null ? null : latest.getTotalScore())
                .listeningScore(latest == null ? null : latest.getListeningScore())
                .readingScore(latest == null ? null : latest.getReadingScore())
                .improvement(improvement)
                .scoreTrend(trend)
                .build();
    }

    private MyAttemptItemResponse toMyAttemptItemResponse(ExamAttempt a) {
        int totalQ = a.getAnswers() != null ? a.getAnswers().size() : 200;
        int correctQ = (a.getListeningCorrect() != null ? a.getListeningCorrect() : 0)
                + (a.getReadingCorrect() != null ? a.getReadingCorrect() : 0);
        return MyAttemptItemResponse.builder()
                .attemptId(a.getId())
                .testId(a.getTest().getId())
                .liveExamSessionId(a.getLiveExamSessionId())
                .testCode(a.getTest().getTestCode())
                .testTitle(a.getTest().getTitle())
                .series(a.getTest().getSeries())
                .testType(a.getTest().getTestType())
                .mode(a.getMode())
                .status(a.getStatus())
                .listeningScore(a.getListeningScore())
                .readingScore(a.getReadingScore())
                .totalScore(a.getTotalScore())
                .totalCorrect(correctQ)
                .totalQuestions(totalQ)
                .timeSpentSeconds(a.getTimeSpentSeconds())
                .startedAt(a.getStartedAt())
                .submittedAt(a.getSubmittedAt())
                .build();
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private Account getAccount(Long accountId) {
        if (accountId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private boolean isLiveAttemptDeadlinePassed(ExamAttempt attempt) {
        if (attempt.getLiveExamSessionId() == null) return false;
        return liveExamSessionRepository.findById(attempt.getLiveExamSessionId())
                .map(session -> !"ACTIVE".equals(session.getStatus()) || !LocalDateTime.now().isBefore(session.getDeadlineAt()))
                .orElse(true);
    }

    private void verifyLiveAttemptHasTime(ExamAttempt attempt) {
        if (isLiveAttemptDeadlinePassed(attempt)) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_IN_PROGRESS);
        }
    }

    private ExamAttempt getAttemptAndVerifyOwnership(Long attemptId, Long currentUserId) {
        if (attemptId == null) {
            throw new AppException(ErrorCode.ATTEMPT_NOT_FOUND);
        }
        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new AppException(ErrorCode.ATTEMPT_NOT_FOUND));

        if (!Objects.equals(attempt.getAccount().getId(), currentUserId)) {
            throw new AppException(ErrorCode.ATTEMPT_ACCESS_DENIED);
        }
        return attempt;
    }

    private List<StudentExamTestItemResponse> mapToStudentTestItemsBatch(List<ToeicTest> tests, Long currentUserId) {
        if (tests == null || tests.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> testIds = tests.stream().map(ToeicTest::getId).collect(Collectors.toList());

        // Batch query total completed counts
        Map<Long, Long> completedCountsMap = new HashMap<>();
        List<Object[]> countRows = attemptRepository.countCompletedAttemptsByTestIdsIn(testIds);
        if (countRows != null) {
            for (Object[] row : countRows) {
                if (row != null && row.length >= 2) {
                    Long testId = (Long) row[0];
                    Long count = (Long) row[1];
                    completedCountsMap.put(testId, count != null ? count : 0L);
                }
            }
        }

        // Batch query user's completed tests and in-progress attempts
        Set<Long> userCompletedTestIds = Collections.emptySet();
        Map<Long, Long> userInProgressMap = new HashMap<>();

        if (currentUserId != null) {
            userCompletedTestIds = attemptRepository.findCompletedTestIdsByAccountIdAndTestIdsIn(currentUserId,
                    testIds);
            List<ExamAttempt> inProgressList = attemptRepository
                    .findInProgressAttemptsByAccountIdAndTestIdsIn(currentUserId, testIds);
            if (inProgressList != null) {
                for (ExamAttempt a : inProgressList) {
                    if (a.getTest() != null && a.getTest().getId() != null) {
                        userInProgressMap.putIfAbsent(a.getTest().getId(), a.getId());
                    }
                }
            }
        }

        final Set<Long> finalUserCompleted = userCompletedTestIds != null ? userCompletedTestIds
                : Collections.emptySet();

        return tests.stream().map(test -> {
            boolean hasCompleted = finalUserCompleted.contains(test.getId());
            Long inProgressId = userInProgressMap.get(test.getId());
            boolean hasInProgress = inProgressId != null;
            long completedCount = completedCountsMap.getOrDefault(test.getId(), 0L);

            return StudentExamTestItemResponse.builder()
                    .id(test.getId())
                    .testCode(test.getTestCode())
                    .title(test.getTitle())
                    .titleVi(test.getTitleVi())
                    .testType(test.getTestType())
                    .targetPart(test.getTargetPart())
                    .totalQuestions(test.getTotalQuestions())
                    .durationMinutes(test.getDurationMinutes())
                    .targetScore(test.getTargetScore())
                    .series(test.getSeries())
                    .seriesId(test.getTestSeries() != null ? test.getTestSeries().getId() : null)
                    .imageUrl(test.getImageUrl())
                    .testNumber(test.getTestNumber())
                    .totalCompletedAttempts(completedCount)
                    .hasCompletedByMe(hasCompleted)
                    .hasInProgressByMe(hasInProgress)
                    .inProgressAttemptId(inProgressId)
                    .createdAt(test.getCreatedAt())
                    .build();
        }).collect(Collectors.toList());
    }

    private StudentExamTestItemResponse mapToStudentTestItem(ToeicTest test, Long currentUserId) {
        boolean hasCompleted = false;
        boolean hasInProgress = false;
        Long inProgressId = null;

        if (currentUserId != null) {
            hasCompleted = attemptRepository.hasCompletedAttempt(currentUserId, test.getId());
            Optional<ExamAttempt> inProgressOpt = attemptRepository.findFirstByAccountIdAndTestIdAndStatusAndMode(
                    currentUserId, test.getId(), AttemptStatus.IN_PROGRESS, AttemptMode.FULL_TEST);
            if (inProgressOpt.isPresent()) {
                hasInProgress = true;
                inProgressId = inProgressOpt.get().getId();
            }
        }

        long completedCount = attemptRepository.countCompletedAttemptsByTestId(test.getId());

        return StudentExamTestItemResponse.builder()
                .id(test.getId())
                .testCode(test.getTestCode())
                .title(test.getTitle())
                .titleVi(test.getTitleVi())
                .testType(test.getTestType())
                .targetPart(test.getTargetPart())
                .totalQuestions(test.getTotalQuestions())
                .durationMinutes(test.getDurationMinutes())
                .targetScore(test.getTargetScore())
                .series(test.getSeries())
                .seriesId(test.getTestSeries() != null ? test.getTestSeries().getId() : null)
                .imageUrl(test.getImageUrl())
                .testNumber(test.getTestNumber())
                .totalCompletedAttempts(completedCount)
                .hasCompletedByMe(hasCompleted)
                .hasInProgressByMe(hasInProgress)
                .inProgressAttemptId(inProgressId)
                .createdAt(test.getCreatedAt())
                .build();
    }

    private ExamQuestionItemResponse mapToExamQuestionItem(TestQuestion tq) {
        Question q = tq.getQuestion();
        QuestionPassage p = q.getPassage();

        return ExamQuestionItemResponse.builder()
                .questionId(q.getId())
                .displayOrder((int) tq.getDisplayOrder())
                .section(tq.getSection())
                .partNumber(q.getPartNumber())
                .questionNumberInPart(q.getQuestionNumberInPart())
                .questionText(q.getQuestionText())
                .audioUrl(q.getAudioUrl())
                .imageUrl(q.getImageUrl())
                .optionA(q.getOptionA())
                .optionB(q.getOptionB())
                .optionC(q.getOptionC())
                .optionD(q.getOptionD())
                .questionType(q.getQuestionType())
                .topicTag(q.getTopicTag())
                .passageId(p != null ? p.getId() : null)
                .passageCode(p != null ? p.getPassageCode() : null)
                .passageTitle(p != null ? p.getPassageTitle() : null)
                .passageText(p != null ? p.getPassageText() : null)
                .passageAudioUrl(p != null ? p.getAudioUrl() : null)
                .passageImageUrls(p != null ? p.getImageUrls() : null)
                .passageType(p != null ? p.getPassageType() : null)
                .build();
    }

    private ExamQuestionItemResponse mapToExamQuestionItem(Question q, int displayOrder) {
        QuestionPassage p = q.getPassage();
        return ExamQuestionItemResponse.builder()
                .questionId(q.getId())
                .displayOrder(displayOrder)
                .section(q.getPartNumber() <= 4 ? "LISTENING" : "READING")
                .partNumber(q.getPartNumber())
                .questionNumberInPart(q.getQuestionNumberInPart())
                .questionText(q.getQuestionText())
                .audioUrl(q.getAudioUrl())
                .imageUrl(q.getImageUrl())
                .optionA(q.getOptionA())
                .optionB(q.getOptionB())
                .optionC(q.getOptionC())
                .optionD(q.getOptionD())
                .questionType(q.getQuestionType())
                .topicTag(q.getTopicTag())
                .passageId(p != null ? p.getId() : null)
                .passageCode(p != null ? p.getPassageCode() : null)
                .passageTitle(p != null ? p.getPassageTitle() : null)
                .passageText(p != null ? p.getPassageText() : null)
                .passageAudioUrl(p != null ? p.getAudioUrl() : null)
                .passageImageUrls(p != null ? p.getImageUrls() : null)
                .passageType(p != null ? p.getPassageType() : null)
                .build();
    }

    private List<ExamQuestionItemResponse> mapToExamQuestionItems(List<Question> questions) {
        List<ExamQuestionItemResponse> responses = new ArrayList<>(questions.size());
        for (int index = 0; index < questions.size(); index++) {
            responses.add(mapToExamQuestionItem(questions.get(index), index + 1));
        }
        return responses;
    }

    private List<Question> getQuestionsForAttempt(ExamAttempt attempt) {
        if (attempt.getMode() == AttemptMode.PRACTICE_REMEDIATION) {
            List<Long> ids = parseQuestionIds(attempt.getPracticeQuestionIds());
            Map<Long, Question> questionsById = questionRepository.findAllById(ids).stream()
                    .collect(Collectors.toMap(Question::getId, Function.identity()));
            if (questionsById.size() != ids.size()) {
                throw new AppException(ErrorCode.QUESTION_NOT_FOUND);
            }
            return ids.stream().map(questionsById::get).toList();
        }
        List<TestQuestion> testQuestions = testQuestionRepository
                .findByTestIdOrderByDisplayOrderAsc(attempt.getTest().getId());
        if ((attempt.getMode() == AttemptMode.PRACTICE_WRONG || attempt.getMode() == AttemptMode.PRACTICE_PART)
                && attempt.getPracticeQuestionIds() != null) {
            Set<Long> ids = new HashSet<>(parseQuestionIds(attempt.getPracticeQuestionIds()));
            testQuestions = testQuestions.stream()
                    .filter(testQuestion -> ids.contains(testQuestion.getQuestion().getId()))
                    .toList();
        }
        return testQuestions.stream().map(TestQuestion::getQuestion).toList();
    }

    private static List<Long> parseQuestionIds(String serializedIds) {
        if (serializedIds == null || serializedIds.isBlank()) return List.of();
        return Arrays.stream(serializedIds.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Long::parseLong)
                .toList();
    }

    private int durationSeconds(ExamAttempt attempt) {
        if (attempt.getMode() == AttemptMode.PRACTICE_REMEDIATION) {
            return Math.max(300, parseQuestionIds(attempt.getPracticeQuestionIds()).size() * 90);
        }
        if (attempt.getMode() == AttemptMode.PRACTICE_WRONG || attempt.getMode() == AttemptMode.PRACTICE_PART) {
            int count = parseQuestionIds(attempt.getPracticeQuestionIds()).size();
            return Math.max(300, count * (attempt.getMode() == AttemptMode.PRACTICE_PART ? 60 : 90));
        }
        return (attempt.getTest().getDurationMinutes() == null ? 120 : attempt.getTest().getDurationMinutes()) * 60;
    }

    private RemediationPlanDay getOwnedRemediationDay(Long planId, Long dayId, Long accountId) {
        RemediationPlanDay day = remediationPlanDayRepository
                .findByIdAndPlan_IdAndPlan_Account_IdAndIsDeletedFalse(dayId, planId, accountId)
                .orElseThrow(() -> new AppException(ErrorCode.ACCESS_DENIED));
        if (day.getStatus() == RemediationPlanDayStatus.COMPLETED) {
            throw new AppException(ErrorCode.REMEDIATION_DAY_NOT_AVAILABLE);
        }
        return day;
    }
}
