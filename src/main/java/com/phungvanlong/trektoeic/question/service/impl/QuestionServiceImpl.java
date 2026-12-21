package com.phungvanlong.trektoeic.question.service.impl;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreateGroupedQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateQuestionRequest;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionImportBatchRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.repository.ToeicTestRepository;
import com.phungvanlong.trektoeic.question.service.QuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final QuestionPassageRepository passageRepository;
    private final ToeicTestRepository testRepository;
    private final QuestionImportBatchRepository batchRepository;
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
            passage = passageRepository.findByIdAndIsDeletedFalse(req.getPassageId())
                    .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        }

        validateQuestionRules(
                req.getPartNumber(),
                req.getQuestionText(),
                req.getAudioUrl(),
                req.getImageUrl(),
                req.getOptionA(),
                req.getOptionB(),
                req.getOptionC(),
                req.getOptionD(),
                req.getCorrectOption(),
                req.getExplanation(),
                req.getPassageId(),
                passage
        );

        String questionCode = req.getQuestionCode();
        if (questionCode != null && !questionCode.trim().isEmpty()) {
            if (questionRepository.existsByQuestionCodeAndIsDeletedFalse(questionCode.trim())) {
                throw new AppException(ErrorCode.QUESTION_CODE_EXISTED);
            }
            questionCode = questionCode.trim();
        } else {
            questionCode = "Q-" + System.currentTimeMillis();
        }

        String optionD = req.getPartNumber() == 2 ? null : req.getOptionD();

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
                .correctOption(req.getCorrectOption().toUpperCase())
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
    @Transactional
    public QuestionResponse createGroupedQuestion(Long passageId, CreateGroupedQuestionRequest req, Long accountId) {
        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        QuestionPassage passage = passageRepository.findByIdAndIsDeletedFalse(passageId)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));

        short partNumber = passage.getPartNumber();

        validateQuestionRules(
                partNumber,
                req.getQuestionText(),
                req.getAudioUrl(),
                req.getImageUrl(),
                req.getOptionA(),
                req.getOptionB(),
                req.getOptionC(),
                req.getOptionD(),
                req.getCorrectOption(),
                req.getExplanation(),
                passageId,
                passage
        );

        String questionCode = req.getQuestionCode();
        if (questionCode != null && !questionCode.trim().isEmpty()) {
            if (questionRepository.existsByQuestionCodeAndIsDeletedFalse(questionCode.trim())) {
                throw new AppException(ErrorCode.QUESTION_CODE_EXISTED);
            }
            questionCode = questionCode.trim();
        } else {
            questionCode = "Q-GRP-" + System.currentTimeMillis();
        }

        String optionD = partNumber == 2 ? null : req.getOptionD();

        Question question = Question.builder()
                .questionCode(questionCode)
                .passage(passage)
                .partNumber(partNumber)
                .questionNumberInPart(req.getQuestionNumberInPart())
                .questionText(req.getQuestionText())
                .audioUrl(req.getAudioUrl() != null ? req.getAudioUrl() : passage.getAudioUrl())
                .imageUrl(req.getImageUrl())
                .optionA(req.getOptionA())
                .optionB(req.getOptionB())
                .optionC(req.getOptionC())
                .optionD(optionD)
                .correctOption(req.getCorrectOption().toUpperCase())
                .difficulty(req.getDifficulty())
                .questionType(req.getQuestionType())
                .topicTag(req.getTopicTag())
                .targetScoreRange(req.getTargetScoreRange())
                .explanation(req.getExplanation())
                .transcript(req.getTranscript())
                .createdBy(creator)
                .build();

        question = questionRepository.save(question);
        log.info("Created Grouped Question id={} code={} in passage id={}", question.getId(), question.getQuestionCode(), passageId);
        return questionMapper.toQuestionResponse(question);
    }

    @Override
    @Transactional
    public QuestionResponse updateQuestion(Long id, UpdateQuestionRequest req) {
        Question question = questionRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));

        // Keep the existing group when an edit request omits passageId. The
        // question editor updates question content and does not edit grouping.
        QuestionPassage passage = question.getPassage();
        Long passageId = passage != null ? passage.getId() : null;
        if (req.getPassageId() != null) {
            passage = passageRepository.findByIdAndIsDeletedFalse(req.getPassageId())
                    .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
            passageId = passage.getId();
        }

        validateQuestionRules(
                req.getPartNumber(),
                req.getQuestionText(),
                req.getAudioUrl(),
                req.getImageUrl(),
                req.getOptionA(),
                req.getOptionB(),
                req.getOptionC(),
                req.getOptionD(),
                req.getCorrectOption(),
                req.getExplanation(),
                passageId,
                passage
        );

        if (req.getQuestionCode() != null && !req.getQuestionCode().trim().isEmpty()) {
            String newCode = req.getQuestionCode().trim();
            if (!newCode.equalsIgnoreCase(question.getQuestionCode())
                    && questionRepository.existsByQuestionCodeAndIsDeletedFalse(newCode)) {
                throw new AppException(ErrorCode.QUESTION_CODE_EXISTED);
            }
            question.setQuestionCode(newCode);
        }

        question.setPassage(passage);
        question.setPartNumber(req.getPartNumber());
        question.setQuestionNumberInPart(req.getQuestionNumberInPart());
        question.setQuestionText(req.getQuestionText());
        question.setAudioUrl(req.getAudioUrl());
        question.setImageUrl(req.getImageUrl());
        question.setOptionA(req.getOptionA());
        question.setOptionB(req.getOptionB());
        question.setOptionC(req.getOptionC());
        question.setOptionD(req.getPartNumber() == 2 ? null : req.getOptionD());
        question.setCorrectOption(req.getCorrectOption().toUpperCase());
        question.setDifficulty(req.getDifficulty());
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
    @Transactional(readOnly = true)
    public QuestionResponse getQuestionById(Long id) {
        Question q = questionRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new AppException(ErrorCode.QUESTION_NOT_FOUND));
        return questionMapper.toQuestionResponse(q);
    }

    @Override
    @Transactional
    public void deleteQuestion(Long id) {
        Question question = questionRepository.findByIdAndIsDeletedFalse(id)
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

    private void validateQuestionRules(
            short partNumber,
            String questionText,
            String audioUrl,
            String imageUrl,
            String optionA,
            String optionB,
            String optionC,
            String optionD,
            String correctOption,
            String explanation,
            Long passageId,
            QuestionPassage passage
    ) {
        // Explanation rule: minimum 20 characters
        if (explanation == null || explanation.trim().length() < 20) {
            throw new AppException(ErrorCode.QUESTION_EXPLANATION_TOO_SHORT);
        }

        // Part 1: Photographs
        if (partNumber == 1) {
            if (imageUrl == null || imageUrl.isBlank()) {
                throw new AppException(ErrorCode.QUESTION_IMAGE_REQUIRED);
            }
            if (audioUrl == null || audioUrl.isBlank()) {
                throw new AppException(ErrorCode.QUESTION_AUDIO_REQUIRED);
            }
            validateFourOptions(correctOption);
        }
        // Part 2: Question - Response
        else if (partNumber == 2) {
            if (audioUrl == null || audioUrl.isBlank()) {
                throw new AppException(ErrorCode.QUESTION_AUDIO_REQUIRED);
            }
            if (optionD != null && !optionD.trim().isEmpty()) {
                throw new AppException(ErrorCode.QUESTION_PART2_OPTION_D_NOT_ALLOWED);
            }
            if (correctOption == null || !List.of("A", "B", "C").contains(correctOption.trim().toUpperCase())) {
                throw new AppException(ErrorCode.QUESTION_PART2_INVALID_CORRECT_OPTION);
            }
        }
        // Part 3 (Conversations) & Part 4 (Talks)
        else if (partNumber == 3 || partNumber == 4) {
            if (passageId == null || passage == null) {
                throw new AppException(ErrorCode.QUESTION_PASSAGE_REQUIRED);
            }
            boolean hasAudio = (audioUrl != null && !audioUrl.isBlank())
                    || (passage.getAudioUrl() != null && !passage.getAudioUrl().isBlank());
            if (!hasAudio) {
                throw new AppException(ErrorCode.QUESTION_AUDIO_REQUIRED);
            }
            validateFourOptions(correctOption);
        }
        // Part 5: Incomplete Sentences
        else if (partNumber == 5) {
            validateFourOptions(correctOption);
        }
        // Part 6 (Text Completion) & Part 7 (Reading Comprehension)
        else if (partNumber == 6 || partNumber == 7) {
            if (passageId == null || passage == null) {
                throw new AppException(ErrorCode.QUESTION_PASSAGE_REQUIRED);
            }
            validateFourOptions(correctOption);
        }
        else {
            validateFourOptions(correctOption);
        }
    }

    private void validateFourOptions(String correctOption) {
        if (correctOption == null || !List.of("A", "B", "C", "D").contains(correctOption.trim().toUpperCase())) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Đáp án đúng phải là một trong các lựa chọn A, B, C, D");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalTests", testRepository.count());
        stats.put("totalQuestions", questionRepository.countByIsDeletedFalse());
        stats.put("totalPassages", passageRepository.count());
        stats.put("totalBatches", batchRepository.count());
        return stats;
    }
}
