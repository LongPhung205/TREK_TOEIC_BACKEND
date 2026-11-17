package com.phungvanlong.trektoeic.question.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.TestQuestion;
import com.phungvanlong.trektoeic.question.entity.ToeicTest;
import com.phungvanlong.trektoeic.question.enums.TestStatus;
import com.phungvanlong.trektoeic.question.enums.TestType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.TestQuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.ToeicTestService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ToeicTestServiceImpl implements ToeicTestService {

    private final ToeicTestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionRepository questionRepository;
    private final AccountRepository accountRepository;
    private final QuestionMapper questionMapper;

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
        }

        short totalQ = req.getTotalQuestions() != null ? req.getTotalQuestions() : (short) 200;
        short duration = req.getDurationMinutes() != null ? req.getDurationMinutes() : (short) 120;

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
                .series(req.getSeries())
                .testNumber(req.getTestNumber())
                .audioFullUrl(req.getAudioFullUrl())
                .createdBy(creator)
                .build();

        test = testRepository.save(test);
        log.info("Created ToeicTest id={} code={}", test.getId(), test.getTestCode());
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
        testRepository.save(test);
        log.info("Soft deleted ToeicTest id={}", id);
    }

    @Override
    @Transactional
    public void assignQuestionsToTest(Long testId, List<Long> questionIds) {
        ToeicTest test = testRepository.findById(testId)
                .orElseThrow(() -> new AppException(ErrorCode.TEST_NOT_FOUND));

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
}
