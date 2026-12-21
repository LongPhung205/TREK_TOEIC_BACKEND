package com.phungvanlong.trektoeic.question.service.impl;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.TestSeries;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.question.repository.TestSeriesRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.AddTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateGroupedQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageWithQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateRandomTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionOrderItem;
import com.phungvanlong.trektoeic.question.dto.request.RandomTestGenerateRequest;
import com.phungvanlong.trektoeic.question.dto.request.RejectTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.ReorderTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateToeicTestRequest;
import com.phungvanlong.trektoeic.question.enums.DifficultyLevel;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.ToeicTestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ToeicTestServiceImpl implements ToeicTestService {

    private final ToeicTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionRepository questionRepository;
    private final QuestionPassageRepository passageRepository;
    private final AccountRepository accountRepository;
    private final TestSeriesRepository testSeriesRepository;
    private final QuestionMapper questionMapper;

    private TestSeries resolveOrCreateSeries(String seriesName) {
        if (seriesName == null || seriesName.trim().isEmpty()) {
            return null;
        }
        String name = seriesName.trim();
        return testSeriesRepository.findBySeriesNameIgnoreCaseAndIsDeletedFalse(name)
                .orElseGet(() -> {
                    String code = name.replaceAll("\\s+", "_").toUpperCase();
                    String category = "OTHER";
                    String lower = name.toLowerCase();
                    if (lower.contains("ets")) category = "ETS";
                    else if (lower.contains("hacker")) category = "HACKER";

                    TestSeries newSeries = TestSeries.builder()
                            .seriesCode(code)
                            .seriesName(name)
                            .category(category)
                            .imageUrl(null)
                            .build();
                    return testSeriesRepository.save(newSeries);
                });
    }

    @Override
    @Transactional
    public ToeicTestResponse createTest(CreateToeicTestRequest req, Long accountId) {
        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        String testCode = req.getTestCode();
        if (testCode == null || testCode.trim().isEmpty()) {
            testCode = "TEST-" + System.currentTimeMillis();
        } else {
            testCode = testCode.trim().toUpperCase();
        }

        if (testRepository.existsByTestCodeAndIsDeletedFalse(testCode)) {
            throw new AppException(ErrorCode.TEST_CODE_EXISTED);
        }

        short totalQ = req.getTotalQuestions() != null ? req.getTotalQuestions() : (short) 200;
        short duration = req.getDurationMinutes() != null ? req.getDurationMinutes() : (short) 120;

        TestSeries series = null;
        if (req.getSeriesId() != null) {
            series = testSeriesRepository.findById(req.getSeriesId()).orElse(null);
        }
        if (series == null && req.getSeries() != null && !req.getSeries().isBlank()) {
            series = resolveOrCreateSeries(req.getSeries());
        }

        String seriesName = series != null ? series.getSeriesName() : (req.getSeries() != null ? req.getSeries().trim() : null);
        String img = req.getImageUrl();
        if ((img == null || img.isBlank()) && series != null) {
            img = series.getImageUrl();
        }

        ToeicTest test = ToeicTest.builder()
                .testCode(testCode)
                .title(req.getTitle())
                .titleVi(req.getTitleVi())
                .testType(req.getTestType() != null ? req.getTestType() : TestType.FULL_TEST)
                .targetPart(req.getTargetPart())
                .totalQuestions(totalQ)
                .durationMinutes(duration)
                .targetScore(req.getTargetScore())
                .status(TestStatus.DRAFT)
                .series(seriesName)
                .testSeries(series)
                .imageUrl(img)
                .testNumber(req.getTestNumber())
                .audioFullUrl(req.getAudioFullUrl())
                .createdBy(creator)
                .build();

        test = testRepository.save(test);
        log.info("Created ToeicTest id={} code={}", test.getId(), test.getTestCode());
        return questionMapper.toTestResponse(test);
    }

    private boolean isModifiable(ToeicTest test) {
        return test.getStatus() == TestStatus.DRAFT
                || test.getStatus() == TestStatus.REJECTED
                || test.getStatus() == TestStatus.ARCHIVED;
    }

    @Override
    @Transactional
    public ToeicTestResponse updateTest(Long id, UpdateToeicTestRequest req) {
        ToeicTest test = testRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE,
                    "Chỉ có thể sửa đề thi ở trạng thái DRAFT, REJECTED hoặc ARCHIVED (hiện tại: " + test.getStatus() + ")");
        }

        if (req.getTitle() != null && !req.getTitle().isBlank()) {
            test.setTitle(req.getTitle().trim());
        }
        if (req.getTitleVi() != null) {
            test.setTitleVi(req.getTitleVi().trim());
        }
        if (req.getDurationMinutes() != null && req.getDurationMinutes() > 0) {
            test.setDurationMinutes(req.getDurationMinutes());
        }
        if (req.getTargetScore() != null) {
            test.setTargetScore(req.getTargetScore());
        }
        if (req.getTestNumber() != null) {
            test.setTestNumber(req.getTestNumber());
        }
        if (req.getImageUrl() != null) {
            test.setImageUrl(req.getImageUrl().trim());
        }
        if (req.getAudioFullUrl() != null) {
            test.setAudioFullUrl(req.getAudioFullUrl().trim());
        }
        if (req.getSeries() != null && !req.getSeries().isBlank()) {
            String seriesName = req.getSeries().trim();
            test.setSeries(seriesName);
            TestSeries series = resolveOrCreateSeries(seriesName);
            test.setTestSeries(series);
            if (test.getImageUrl() == null && series != null && series.getImageUrl() != null) {
                test.setImageUrl(series.getImageUrl());
            }
        }

        test = testRepository.save(test);
        log.info("Updated ToeicTest id={} title='{}'", test.getId(), test.getTitle());
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional(readOnly = true)
    public ToeicTestResponse getTestById(Long id) {
        ToeicTest test = testRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional(readOnly = true)
    public ToeicTestDetailResponse getTestDetail(Long id) {
        ToeicTest test = testRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
        List<TestQuestion> items = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(id);
        return questionMapper.toTestDetailResponse(test, items);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ToeicTestResponse> filterTests(ToeicTestFilterRequest filter, Pageable pageable) {
        Specification<ToeicTest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (filter.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), filter.getStatus()));
            }
            if (filter.getTestType() != null) {
                predicates.add(cb.equal(root.get("testType"), filter.getTestType()));
            }
            if (filter.getSeries() != null && !filter.getSeries().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("series")), "%" + filter.getSeries().toLowerCase() + "%"));
            }
            if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                String kw = "%" + filter.getKeyword().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), kw),
                        cb.like(cb.lower(root.get("testCode")), kw)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return testRepository.findAll(spec, pageable).map(questionMapper::toTestResponse);
    }

    @Override
    @Transactional
    public void deleteTest(Long id) {
        ToeicTest test = testRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));
        test.setDeleted(true);
        if (test.getTestCode() != null && !test.getTestCode().contains("_DELETED_")) {
            test.setTestCode(test.getTestCode() + "_DELETED_" + id);
        }
        testRepository.save(test);
        log.info("Soft deleted ToeicTest id={} newCode={}", id, test.getTestCode());
    }

    @Override
    @Transactional
    public void assignQuestionsToTest(Long testId, List<Long> questionIds) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        short order = 1;
        for (Long qId : questionIds) {
            Question question = questionRepository.findById(qId).orElse(null);
            if (question == null) continue;

            String section = (question.getPartNumber() <= 4) ? "LISTENING" : "READING";

            TestQuestion tq = TestQuestion.builder()
                    .test(test)
                    .question(question)
                    .displayOrder(order++)
                    .section(section)
                    .build();
            testQuestionRepository.save(tq);
        }
    }

    @Override
    @Transactional
    public ToeicTestDetailResponse generateRandomTest(Long testId, RandomTestGenerateRequest request) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        TestType targetType = (request != null && request.getTestType() != null) ? request.getTestType() : test.getTestType();
        Short targetPart = (request != null && request.getTargetPart() != null) ? request.getTargetPart() : test.getTargetPart();
        Map<Integer, Integer> customDist = (request != null) ? request.getPartDistribution() : null;
        String seriesFilter = (request != null) ? request.getSeries() : test.getSeries();
        Map<DifficultyLevel, Integer> diffMix = (request != null) ? request.getDifficultyMix() : null;

        Map<Integer, Integer> distribution = resolveDistribution(targetType, customDist, targetPart);

        testQuestionRepository.deleteByTestId(testId);

        List<Question> selectedQuestions = sampleQuestionsForTest(distribution, seriesFilter, diffMix);
        if (selectedQuestions.isEmpty()) {
            throw new AppException(ErrorCode.NOT_ENOUGH_QUESTIONS);
        }

        short displayOrder = 1;
        List<TestQuestion> testQuestions = new ArrayList<>();
        for (Question q : selectedQuestions) {
            String section = (q.getPartNumber() <= 4) ? "LISTENING" : "READING";
            TestQuestion tq = TestQuestion.builder()
                    .test(test)
                    .question(q)
                    .displayOrder(displayOrder++)
                    .section(section)
                    .build();
            testQuestions.add(tq);
        }
        testQuestionRepository.saveAll(testQuestions);

        test.setTestType(targetType);
        test.setTargetPart(targetPart);
        test.setTotalQuestions((short) testQuestions.size());
        testRepository.save(test);

        log.info("Generated random questions for test id={} total={}", testId, testQuestions.size());
        return questionMapper.toTestDetailResponse(test, testQuestions);
    }

    @Override
    @Transactional
    public ToeicTestDetailResponse createAndGenerateRandomTest(CreateRandomTestRequest request, Long accountId) {
        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        String testCode = "TEST-RND-" + System.currentTimeMillis();
        short duration = request.getDurationMinutes() != null ? request.getDurationMinutes() : (short) 120;

        TestSeries series = resolveOrCreateSeries(request.getSeries());
        String img = series != null ? series.getImageUrl() : null;

        ToeicTest test = ToeicTest.builder()
                .testCode(testCode)
                .title(request.getTitle())
                .titleVi(request.getTitleVi() != null ? request.getTitleVi() : request.getTitle())
                .testType(request.getTestType())
                .targetPart(request.getTargetPart())
                .durationMinutes(duration)
                .targetScore(request.getTargetScore())
                .status(TestStatus.DRAFT)
                .series(request.getSeries())
                .testSeries(series)
                .imageUrl(img)
                .testNumber(request.getTestNumber())
                .createdBy(creator)
                .build();

        test = testRepository.save(test);

        RandomTestGenerateRequest genReq = RandomTestGenerateRequest.builder()
                .testType(request.getTestType())
                .targetPart(request.getTargetPart())
                .series(request.getSeries())
                .partDistribution(request.getPartDistribution())
                .difficultyMix(request.getDifficultyMix())
                .build();

        return generateRandomTest(test.getId(), genReq);
    }

    @Override
    @Transactional
    public ToeicTestDetailResponse addQuestionsToTest(Long testId, AddTestQuestionsRequest request) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        short currentMaxOrder = testQuestionRepository.findFirstByTestIdOrderByDisplayOrderDesc(testId)
                .map(TestQuestion::getDisplayOrder)
                .orElse((short) 0);

        List<TestQuestion> newItems = new ArrayList<>();
        for (Long qId : request.getQuestionIds()) {
            if (testQuestionRepository.existsByTestIdAndQuestionId(testId, qId)) {
                continue;
            }
            Question q = questionRepository.findByIdAndIsDeletedFalse(qId)
                    .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));

            currentMaxOrder++;
            String section = q.getPartNumber() <= 4 ? "LISTENING" : "READING";
            TestQuestion tq = TestQuestion.builder()
                    .test(test)
                    .question(q)
                    .displayOrder(currentMaxOrder)
                    .section(section)
                    .build();
            newItems.add(tq);
        }

        if (!newItems.isEmpty()) {
            testQuestionRepository.saveAll(newItems);
        }

        long total = testQuestionRepository.countByTestId(testId);
        test.setTotalQuestions((short) total);
        testRepository.save(test);

        List<TestQuestion> allItems = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
        return questionMapper.toTestDetailResponse(test, allItems);
    }

    @Override
    @Transactional
    public ToeicTestDetailResponse addSingleQuestion(Long testId, CreateQuestionRequest req, Long accountId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        String questionCode = req.getQuestionCode();
        if (questionCode == null || questionCode.trim().isEmpty()) {
            questionCode = "Q-" + test.getTestCode() + "-P" + req.getPartNumber() + "-" + System.currentTimeMillis();
        }

        QuestionPassage passage = null;
        if (req.getPassageId() != null) {
            passage = passageRepository.findByIdAndIsDeletedFalse(req.getPassageId())
                    .orElse(null);
        }

        Question q = Question.builder()
                .questionCode(questionCode)
                .passage(passage)
                .partNumber(req.getPartNumber())
                .questionNumberInPart(req.getQuestionNumberInPart())
                .questionText(req.getQuestionText())
                .audioUrl(req.getAudioUrl())
                .imageUrl(req.getImageUrl())
                .optionA(req.getOptionA())
                .optionB(req.getOptionB())
                .optionC(req.getOptionC())
                .optionD(req.getOptionD())
                .correctOption(req.getCorrectOption() != null ? req.getCorrectOption().toUpperCase() : "A")
                .difficulty(req.getDifficulty() != null ? req.getDifficulty() : DifficultyLevel.MEDIUM)
                .questionType(req.getQuestionType())
                .topicTag(req.getTopicTag())
                .targetScoreRange(req.getTargetScoreRange())
                .explanation(req.getExplanation() != null ? req.getExplanation() : "Chưa có lời giải chi tiết")
                .transcript(req.getTranscript())
                .createdBy(creator)
                .build();

        q = questionRepository.save(q);
        log.info("Created Question id={} code={} directly in testId={}", q.getId(), q.getQuestionCode(), testId);

        return addQuestionsToTest(testId, AddTestQuestionsRequest.builder()
                .questionIds(List.of(q.getId()))
                .build());
    }

    @Override
    @Transactional
    public ToeicTestDetailResponse addGroupedQuestions(Long testId, CreatePassageWithQuestionsRequest req, Long accountId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        String passageCode = req.getPassageCode();
        if (passageCode == null || passageCode.trim().isEmpty()) {
            passageCode = "PAS-" + test.getTestCode() + "-P" + req.getPartNumber() + "-" + System.currentTimeMillis();
        }

        QuestionPassage passage = QuestionPassage.builder()
                .passageCode(passageCode)
                .partNumber(req.getPartNumber())
                .passageTitle(req.getPassageTitle() != null ? req.getPassageTitle() : "Đoạn văn Part " + req.getPartNumber())
                .passageText(req.getPassageText())
                .audioUrl(req.getAudioUrl())
                .imageUrls(req.getImageUrls() != null ? req.getImageUrls() : List.of())
                .passageType(req.getPassageType() != null ? req.getPassageType() : PassageType.ARTICLE)
                .createdBy(creator)
                .build();

        passage = passageRepository.save(passage);
        log.info("Created QuestionPassage id={} code={} for testId={}", passage.getId(), passage.getPassageCode(), testId);

        List<Long> questionIds = new ArrayList<>();
        int subIdx = 1;
        for (CreateGroupedQuestionRequest qReq : req.getQuestions()) {
            String qCode = qReq.getQuestionCode();
            if (qCode == null || qCode.trim().isEmpty()) {
                qCode = passage.getPassageCode() + "-Q" + subIdx;
            }

            Question q = Question.builder()
                    .questionCode(qCode)
                    .passage(passage)
                    .partNumber(req.getPartNumber())
                    .questionNumberInPart(qReq.getQuestionNumberInPart())
                    .questionText(qReq.getQuestionText())
                    .audioUrl(qReq.getAudioUrl() != null ? qReq.getAudioUrl() : req.getAudioUrl())
                    .imageUrl(qReq.getImageUrl())
                    .optionA(qReq.getOptionA())
                    .optionB(qReq.getOptionB())
                    .optionC(qReq.getOptionC())
                    .optionD(qReq.getOptionD())
                    .correctOption(qReq.getCorrectOption() != null ? qReq.getCorrectOption().toUpperCase() : "A")
                    .difficulty(qReq.getDifficulty() != null ? qReq.getDifficulty() : DifficultyLevel.MEDIUM)
                    .questionType(qReq.getQuestionType())
                    .topicTag(qReq.getTopicTag())
                    .targetScoreRange(qReq.getTargetScoreRange())
                    .explanation(qReq.getExplanation() != null ? qReq.getExplanation() : "Chưa có lời giải chi tiết")
                    .transcript(passage.getPassageText())
                    .createdBy(creator)
                    .build();

            q = questionRepository.save(q);
            questionIds.add(q.getId());
            subIdx++;
        }

        return addQuestionsToTest(testId, AddTestQuestionsRequest.builder()
                .questionIds(questionIds)
                .build());
    }

    @Override
    @Transactional
    public ToeicTestDetailResponse removeQuestionFromTest(Long testId, Long questionId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        testQuestionRepository.deleteByTestIdAndQuestionId(testId, questionId);

        List<TestQuestion> remaining = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
        short order = 1;
        for (TestQuestion tq : remaining) {
            tq.setDisplayOrder(order++);
        }
        testQuestionRepository.saveAll(remaining);

        test.setTotalQuestions((short) remaining.size());
        testRepository.save(test);

        return questionMapper.toTestDetailResponse(test, remaining);
    }

    @Override
    @Transactional
    public ToeicTestDetailResponse reorderTestQuestions(Long testId, ReorderTestQuestionsRequest request) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_NOT_MODIFIABLE);
        }

        for (QuestionOrderItem item : request.getOrders()) {
            TestQuestion tq = testQuestionRepository.findByTestIdAndQuestionId(testId, item.getQuestionId())
                    .orElse(null);
            if (tq != null) {
                tq.setDisplayOrder(item.getDisplayOrder());
                testQuestionRepository.save(tq);
            }
        }

        List<TestQuestion> updatedList = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
        return questionMapper.toTestDetailResponse(test, updatedList);
    }

    // ==========================================
    // Phase 4: Approval Workflow & Publication
    // ==========================================

    @Override
    @Transactional
    public ToeicTestResponse submitReview(Long testId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (!isModifiable(test)) {
            throw new AppException(ErrorCode.TEST_INVALID_STATUS_TRANSITION,
                    "Chỉ có thể gửi phê duyệt đề thi đang ở trạng thái DRAFT, REJECTED hoặc ARCHIVED (hiện tại: " + test.getStatus() + ")");
        }

        List<TestQuestion> items = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
        validateTestBeforeSubmit(test, items);

        test.setStatus(TestStatus.PENDING_REVIEW);
        test.setRejectionReason(null);
        test = testRepository.save(test);

        log.info("Test id={} code={} submitted for review", test.getId(), test.getTestCode());
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional
    public ToeicTestResponse approveTest(Long testId, Long approverId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (test.getStatus() != TestStatus.PENDING_REVIEW) {
            throw new AppException(ErrorCode.TEST_INVALID_STATUS_TRANSITION,
                    "Chỉ có thể phê duyệt đề thi đang ở trạng thái PENDING_REVIEW (hiện tại: " + test.getStatus() + ")");
        }

        Account approver = null;
        if (approverId != null) {
            approver = accountRepository.findById(approverId).orElse(null);
        }

        test.setStatus(TestStatus.APPROVED);
        test.setApprovedBy(approver);
        test.setApprovedAt(LocalDateTime.now());
        test.setRejectionReason(null);
        test = testRepository.save(test);

        log.info("Test id={} code={} approved by accountId={}", test.getId(), test.getTestCode(), approverId);
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional
    public ToeicTestResponse rejectTest(Long testId, RejectTestRequest request, Long rejectorId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (test.getStatus() != TestStatus.PENDING_REVIEW) {
            throw new AppException(ErrorCode.TEST_INVALID_STATUS_TRANSITION,
                    "Chỉ có thể từ chối đề thi đang ở trạng thái PENDING_REVIEW (hiện tại: " + test.getStatus() + ")");
        }

        if (request == null || request.getRejectionReason() == null || request.getRejectionReason().isBlank()) {
            throw new AppException(ErrorCode.TEST_REJECTION_REASON_REQUIRED);
        }

        test.setStatus(TestStatus.REJECTED);
        test.setRejectionReason(request.getRejectionReason().trim());
        test = testRepository.save(test);

        log.info("Test id={} code={} rejected. Reason: {}", test.getId(), test.getTestCode(), test.getRejectionReason());
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional
    public ToeicTestResponse publishTest(Long testId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (test.getStatus() != TestStatus.APPROVED && test.getStatus() != TestStatus.DRAFT) {
            throw new AppException(ErrorCode.TEST_INVALID_STATUS_TRANSITION,
                    "Chỉ có thể phát hành đề thi đã được phê duyệt (APPROVED) hoặc bản nháp hợp lệ (hiện tại: " + test.getStatus() + ")");
        }

        test.setStatus(TestStatus.PUBLISHED);
        test = testRepository.save(test);

        log.info("Test id={} code={} published", test.getId(), test.getTestCode());
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional
    public ToeicTestResponse archiveTest(Long testId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (test.getStatus() != TestStatus.PUBLISHED && test.getStatus() != TestStatus.APPROVED) {
            throw new AppException(ErrorCode.TEST_INVALID_STATUS_TRANSITION,
                    "Chỉ có thể lưu trữ đề thi đang phát hành hoặc đã duyệt (hiện tại: " + test.getStatus() + ")");
        }

        test.setStatus(TestStatus.ARCHIVED);
        test = testRepository.save(test);

        log.info("Test id={} code={} archived", test.getId(), test.getTestCode());
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional
    public ToeicTestResponse unarchiveTest(Long testId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        if (test.getStatus() != TestStatus.ARCHIVED) {
            throw new AppException(ErrorCode.TEST_INVALID_STATUS_TRANSITION,
                    "Chỉ có thể khôi phục lưu trữ đề thi đang ở trạng thái ARCHIVED (hiện tại: " + test.getStatus() + ")");
        }

        test.setStatus(TestStatus.PUBLISHED);
        test = testRepository.save(test);

        log.info("Test id={} code={} unarchived", test.getId(), test.getTestCode());
        return questionMapper.toTestResponse(test);
    }

    @Override
    @Transactional(readOnly = true)
    public ToeicTestDetailResponse getExamPaperPreview(Long testId) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

        List<TestQuestion> items = testQuestionRepository.findByTestIdOrderByDisplayOrderAsc(testId);
        ToeicTestDetailResponse fullDetail = questionMapper.toTestDetailResponse(test, items);

        // Security: Mask answers & explanations for student exam view
        if (fullDetail != null && fullDetail.getQuestions() != null) {
            for (var item : fullDetail.getQuestions()) {
                if (item.getQuestion() != null) {
                    item.getQuestion().setCorrectOption(null);
                    item.getQuestion().setExplanation(null);
                    item.getQuestion().setTranscript(null);
                }
            }
        }

        return fullDetail;
    }

    private void validateTestBeforeSubmit(ToeicTest test, List<TestQuestion> items) {
        if (items.isEmpty()) {
            throw new AppException(ErrorCode.TEST_QUESTION_COUNT_INVALID, "Đề thi chưa có bất kỳ câu hỏi nào");
        }

        if (test.getTestType() == TestType.FULL_TEST) {
            if (items.size() != 200) {
                throw new AppException(ErrorCode.TEST_QUESTION_COUNT_INVALID,
                        "Đề thi Full Test bắt buộc phải có đủ đúng 200 câu hỏi (hiện có: " + items.size() + " câu)");
            }
        } else if (test.getTestType() == TestType.MINI_TEST) {
            if (items.size() < 20) {
                throw new AppException(ErrorCode.TEST_QUESTION_COUNT_INVALID,
                        "Đề thi Mini Test phải có tối thiểu 20 câu hỏi (hiện có: " + items.size() + " câu)");
            }
        }

        Set<String> seenCodes = new HashSet<>();
        for (TestQuestion item : items) {
            Question q = item.getQuestion();
            if (q == null) {
                throw new AppException(ErrorCode.TEST_INCOMPLETE_QUESTIONS, "Phát hiện câu hỏi không hợp lệ trong đề thi");
            }

            if (q.getQuestionCode() != null) {
                if (!seenCodes.add(q.getQuestionCode())) {
                    throw new AppException(ErrorCode.VALIDATION_FAILED, "Phát hiện câu hỏi trùng lặp trong đề: " + q.getQuestionCode());
                }
            }

            if (q.getExplanation() == null || q.getExplanation().trim().length() < 20) {
                throw new AppException(ErrorCode.TEST_INCOMPLETE_QUESTIONS,
                        "Câu hỏi " + q.getQuestionCode() + " chưa có lời giải thích hoặc lời giải thích quá ngắn (tối thiểu 20 ký tự)");
            }

            if (q.getPartNumber() <= 4) {
                boolean hasAudio = (q.getAudioUrl() != null && !q.getAudioUrl().isBlank())
                        || (q.getPassage() != null && q.getPassage().getAudioUrl() != null && !q.getPassage().getAudioUrl().isBlank());
                if (!hasAudio) {
                    throw new AppException(ErrorCode.TEST_MISSING_AUDIO,
                            "Câu hỏi phần Nghe " + q.getQuestionCode() + " (Part " + q.getPartNumber() + ") thiếu tệp âm thanh");
                }
            }

            if (q.getPartNumber() == 1) {
                if (q.getImageUrl() == null || q.getImageUrl().isBlank()) {
                    throw new AppException(ErrorCode.QUESTION_IMAGE_REQUIRED,
                            "Câu hỏi Part 1 " + q.getQuestionCode() + " thiếu hình ảnh");
                }
            }

            if (q.getPartNumber() == 3 || q.getPartNumber() == 4 || q.getPartNumber() == 6 || q.getPartNumber() == 7) {
                if (q.getPassage() == null) {
                    throw new AppException(ErrorCode.QUESTION_PASSAGE_REQUIRED,
                            "Câu hỏi Part " + q.getPartNumber() + " (" + q.getQuestionCode() + ") phải thuộc một đoạn văn hoặc bài nghe chùm");
                }
            }
        }
    }

    private List<Question> sampleQuestionsForTest(
            Map<Integer, Integer> distribution,
            String seriesFilter,
            Map<DifficultyLevel, Integer> difficultyMix
    ) {
        List<Question> result = new ArrayList<>();

        for (int part = 1; part <= 7; part++) {
            int targetCount = distribution.getOrDefault(part, 0);
            if (targetCount <= 0) continue;

            if (part == 1 || part == 2 || part == 5) {
                List<Question> candidates = questionRepository.findByPartNumberAndIsDeletedFalse((short) part);
                if (seriesFilter != null && !seriesFilter.isBlank()) {
                    String sFilter = seriesFilter.toUpperCase().replaceAll("\\s+", "");
                    List<Question> filtered = candidates.stream()
                            .filter(q -> q.getQuestionCode() != null && q.getQuestionCode().toUpperCase().contains(sFilter))
                            .collect(Collectors.toList());
                    if (!filtered.isEmpty()) {
                        candidates = filtered;
                    }
                }

                Collections.shuffle(candidates);
                int take = Math.min(targetCount, candidates.size());
                result.addAll(candidates.subList(0, take));
            } else {
                List<QuestionPassage> candidatePassages = passageRepository.findByPartNumberAndIsDeletedFalse((short) part);
                if (seriesFilter != null && !seriesFilter.isBlank()) {
                    String sFilter = seriesFilter.toUpperCase().replaceAll("\\s+", "");
                    List<QuestionPassage> filtered = candidatePassages.stream()
                            .filter(p -> p.getPassageCode() != null && p.getPassageCode().toUpperCase().contains(sFilter))
                            .collect(Collectors.toList());
                    if (!filtered.isEmpty()) {
                        candidatePassages = filtered;
                    }
                }

                List<Question> partQuestions = samplePassagesExact(candidatePassages, targetCount, part);
                result.addAll(partQuestions);
            }
        }

        return result;
    }

    private List<Question> samplePassagesExact(List<QuestionPassage> candidatePassages, int targetCount, int part) {
        if (candidatePassages == null || candidatePassages.isEmpty() || targetCount <= 0) {
            return Collections.emptyList();
        }

        List<PassageGroup> allGroups = new ArrayList<>();
        Map<Integer, List<PassageGroup>> bySize = new HashMap<>();

        for (QuestionPassage p : candidatePassages) {
            List<Question> pQuestions = questionRepository
                    .findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(p.getId());
            if (pQuestions.isEmpty()) continue;
            PassageGroup pg = new PassageGroup(p, pQuestions);
            allGroups.add(pg);
            bySize.computeIfAbsent(pQuestions.size(), k -> new ArrayList<>()).add(pg);
        }

        if (allGroups.isEmpty()) {
            return Collections.emptyList();
        }

        // 1. Authentic TOEIC breakdown for Part 7 Full Test (target = 54):
        // 4 passages x 2 Qs (8) + 3 passages x 3 Qs (9) + 3 passages x 4 Qs (12) + 5 passages x 5 Qs (25) = 54 Qs
        if (part == 7 && targetCount == 54) {
            List<PassageGroup> s2 = bySize.getOrDefault(2, Collections.emptyList());
            List<PassageGroup> s3 = bySize.getOrDefault(3, Collections.emptyList());
            List<PassageGroup> s4 = bySize.getOrDefault(4, Collections.emptyList());
            List<PassageGroup> s5 = bySize.getOrDefault(5, Collections.emptyList());

            if (s2.size() >= 4 && s3.size() >= 3 && s4.size() >= 3 && s5.size() >= 5) {
                Collections.shuffle(s2);
                Collections.shuffle(s3);
                Collections.shuffle(s4);
                Collections.shuffle(s5);

                List<Question> selected = new ArrayList<>();
                for (int i = 0; i < 4; i++) selected.addAll(s2.get(i).questions);
                for (int i = 0; i < 3; i++) selected.addAll(s3.get(i).questions);
                for (int i = 0; i < 3; i++) selected.addAll(s4.get(i).questions);
                for (int i = 0; i < 5; i++) selected.addAll(s5.get(i).questions);
                return selected;
            }
        }

        // 2. Authentic TOEIC breakdown for Part 6 Full Test (target = 16: 4 passages x 4 Qs = 16 Qs)
        if (part == 6 && targetCount == 16) {
            List<PassageGroup> s4 = bySize.getOrDefault(4, Collections.emptyList());
            if (s4.size() >= 4) {
                Collections.shuffle(s4);
                List<Question> selected = new ArrayList<>();
                for (int i = 0; i < 4; i++) selected.addAll(s4.get(i).questions);
                return selected;
            }
        }

        // 3. Authentic TOEIC breakdown for Part 3 Full Test (target = 39: 13 passages x 3 Qs = 39 Qs)
        if (part == 3 && targetCount == 39) {
            List<PassageGroup> s3 = bySize.getOrDefault(3, Collections.emptyList());
            if (s3.size() >= 13) {
                Collections.shuffle(s3);
                List<Question> selected = new ArrayList<>();
                for (int i = 0; i < 13; i++) selected.addAll(s3.get(i).questions);
                return selected;
            }
        }

        // 4. Authentic TOEIC breakdown for Part 4 Full Test (target = 30: 10 passages x 3 Qs = 30 Qs)
        if (part == 4 && targetCount == 30) {
            List<PassageGroup> s3 = bySize.getOrDefault(3, Collections.emptyList());
            if (s3.size() >= 10) {
                Collections.shuffle(s3);
                List<Question> selected = new ArrayList<>();
                for (int i = 0; i < 10; i++) selected.addAll(s3.get(i).questions);
                return selected;
            }
        }

        // 5. Dynamic Programming Subset Sum for exact target count
        Collections.shuffle(allGroups);
        Map<Integer, List<PassageGroup>> dp = new HashMap<>();
        dp.put(0, new ArrayList<>());

        for (PassageGroup group : allGroups) {
            int size = group.questions.size();
            if (size <= 0 || size > targetCount) continue;

            Map<Integer, List<PassageGroup>> nextDp = new HashMap<>(dp);
            for (Map.Entry<Integer, List<PassageGroup>> entry : dp.entrySet()) {
                int newSum = entry.getKey() + size;
                if (newSum <= targetCount && !nextDp.containsKey(newSum)) {
                    List<PassageGroup> combo = new ArrayList<>(entry.getValue());
                    combo.add(group);
                    nextDp.put(newSum, combo);
                    if (newSum == targetCount) {
                        break;
                    }
                }
            }
            dp = nextDp;
            if (dp.containsKey(targetCount)) {
                break;
            }
        }

        List<PassageGroup> chosenGroups = dp.get(targetCount);
        if (chosenGroups == null) {
            int bestSum = dp.keySet().stream().filter(s -> s <= targetCount).max(Integer::compareTo).orElse(0);
            chosenGroups = dp.getOrDefault(bestSum, Collections.emptyList());
        }

        List<Question> selected = new ArrayList<>();
        for (PassageGroup g : chosenGroups) {
            selected.addAll(g.questions);
        }
        return selected;
    }

    private static class PassageGroup {
        final QuestionPassage passage;
        final List<Question> questions;

        PassageGroup(QuestionPassage passage, List<Question> questions) {
            this.passage = passage;
            this.questions = questions;
        }
    }

    private Map<Integer, Integer> resolveDistribution(TestType testType, Map<Integer, Integer> customDist, Short targetPart) {
        if (customDist != null && !customDist.isEmpty()) {
            return customDist;
        }

        Map<Integer, Integer> dist = new HashMap<>();
        if (testType == TestType.FULL_TEST) {
            dist.put(1, 6);
            dist.put(2, 25);
            dist.put(3, 39);
            dist.put(4, 30);
            dist.put(5, 30);
            dist.put(6, 16);
            dist.put(7, 54);
        } else if (testType == TestType.MINI_TEST) {
            dist.put(1, 3);
            dist.put(2, 7);
            dist.put(3, 12);
            dist.put(4, 9);
            dist.put(5, 10);
            dist.put(6, 4);
            dist.put(7, 15);
        } else if (testType == TestType.SKILL_PRACTICE && targetPart != null) {
            short p = targetPart;
            if (p == 1) dist.put(1, 6);
            else if (p == 2) dist.put(2, 25);
            else if (p == 3) dist.put(3, 39);
            else if (p == 4) dist.put(4, 30);
            else if (p == 5) dist.put(5, 30);
            else if (p == 6) dist.put(6, 16);
            else if (p == 7) dist.put(7, 54);
            else dist.put((int) p, 20);
        } else {
            dist.put(1, 3);
            dist.put(2, 10);
            dist.put(3, 15);
            dist.put(4, 12);
            dist.put(5, 15);
            dist.put(6, 8);
            dist.put(7, 20);
        }
        return dist;
    }
}
