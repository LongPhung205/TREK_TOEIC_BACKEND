package com.phungvanlong.trektoeic.question.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionFilterRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.service.QuestionService;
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
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final QuestionPassageRepository passageRepository;
    private final AccountRepository accountRepository;
    private final QuestionMapper questionMapper;

    @Override
    @Transactional
    public QuestionResponse createQuestion(CreateQuestionRequest req, Long accountId) {
        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        QuestionPassage passage = null;
        if (req.getPassageId() != null) {
            passage = passageRepository.findById(req.getPassageId())
                    .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        }

        String questionCode = req.getQuestionCode();
        if (questionCode == null || questionCode.trim().isEmpty()) {
            questionCode = "Q-" + System.currentTimeMillis();
        }

        // Validate Part 2: Part 2 has no option D
        String optionD = req.getOptionD();
        if (req.getPartNumber() == 2) {
            optionD = null;
        }

        Question question = Question.builder()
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
                .optionD(optionD)
                .correctOption(req.getCorrectOption() != null ? req.getCorrectOption().toUpperCase() : "A")
                .difficulty(req.getDifficulty())
                .questionType(req.getQuestionType())
                .topicTag(req.getTopicTag())
                .targetScoreRange(req.getTargetScoreRange())
                .explanation(req.getExplanation())
                .transcript(req.getTranscript())
                .createdBy(creator)
                .build();

        question = questionRepository.save(question);
        log.info("Created Question id={} code={}", question.getId(), question.getQuestionCode());
        return questionMapper.toQuestionResponse(question);
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionResponse getQuestionById(Long id) {
        Question q = questionRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));
        return questionMapper.toQuestionResponse(q);
    }

    @Override
    @Transactional
    public QuestionResponse updateQuestion(Long id, CreateQuestionRequest req) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));

        if (req.getPassageId() != null) {
            QuestionPassage passage = passageRepository.findById(req.getPassageId())
                    .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
            question.setPassage(passage);
        } else {
            question.setPassage(null);
        }

        question.setPartNumber(req.getPartNumber());
        question.setQuestionNumberInPart(req.getQuestionNumberInPart());
        question.setQuestionText(req.getQuestionText());
        question.setAudioUrl(req.getAudioUrl());
        question.setImageUrl(req.getImageUrl());
        question.setOptionA(req.getOptionA());
        question.setOptionB(req.getOptionB());
        question.setOptionC(req.getOptionC());
        question.setOptionD(req.getPartNumber() == 2 ? null : req.getOptionD());
        if (req.getCorrectOption() != null) {
            question.setCorrectOption(req.getCorrectOption().toUpperCase());
        }
        if (req.getDifficulty() != null) {
            question.setDifficulty(req.getDifficulty());
        }
        question.setQuestionType(req.getQuestionType());
        question.setTopicTag(req.getTopicTag());
        question.setTargetScoreRange(req.getTargetScoreRange());
        question.setExplanation(req.getExplanation());
        question.setTranscript(req.getTranscript());

        question = questionRepository.save(question);
        log.info("Updated Question id={} code={}", question.getId(), question.getQuestionCode());
        return questionMapper.toQuestionResponse(question);
    }

    @Override
    @Transactional
    public void deleteQuestion(Long id) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));
        question.setDeleted(true);
        questionRepository.save(question);
        log.info("Soft deleted Question id={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuestionResponse> filterQuestions(QuestionFilterRequest filter, Pageable pageable) {
        Specification<Question> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (filter.getPartNumber() != null) {
                predicates.add(cb.equal(root.get("partNumber"), filter.getPartNumber()));
            }
            if (filter.getDifficulty() != null) {
                predicates.add(cb.equal(root.get("difficulty"), filter.getDifficulty()));
            }
            if (filter.getQuestionType() != null && !filter.getQuestionType().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("questionType")), "%" + filter.getQuestionType().toLowerCase() + "%"));
            }
            if (filter.getTopicTag() != null && !filter.getTopicTag().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("topicTag")), "%" + filter.getTopicTag().toLowerCase() + "%"));
            }
            if (filter.getPassageId() != null) {
                predicates.add(cb.equal(root.get("passage").get("id"), filter.getPassageId()));
            }
            if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                String kw = "%" + filter.getKeyword().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("questionText")), kw),
                        cb.like(cb.lower(root.get("questionCode")), kw)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return questionRepository.findAll(spec, pageable).map(questionMapper::toQuestionResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionResponse> getQuestionsByPassage(Long passageId) {
        return questionRepository.findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(passageId)
                .stream()
                .map(questionMapper::toQuestionResponse)
                .collect(Collectors.toList());
    }
}
