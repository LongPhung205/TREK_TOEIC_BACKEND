package com.phungvanlong.trektoeic.question.service.impl;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.criteria.*;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.question.entity.Question;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.request.PassageFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdatePassageRequest;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.repository.QuestionRepository;
import com.phungvanlong.trektoeic.question.service.QuestionPassageService;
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
public class QuestionPassageServiceImpl implements QuestionPassageService {

    private final QuestionPassageRepository passageRepository;
    private final QuestionRepository questionRepository;
    private final AccountRepository accountRepository;
    private final QuestionMapper questionMapper;

    @Override
    @Transactional
    public QuestionPassageResponse createPassage(CreatePassageRequest req, Long accountId) {
        Account creator = null;
        if (accountId != null) {
            creator = accountRepository.findById(accountId).orElse(null);
        }

        String passageCode = req.getPassageCode();
        if (passageCode != null && !passageCode.trim().isEmpty()) {
            if (passageRepository.existsByPassageCodeAndIsDeletedFalse(passageCode.trim())) {
                throw new AppException(ErrorCode.PASSAGE_CODE_EXISTED);
            }
            passageCode = passageCode.trim();
        } else {
            passageCode = "PAS-" + System.currentTimeMillis();
        }

        QuestionPassage passage = QuestionPassage.builder()
                .passageCode(passageCode)
                .partNumber(req.getPartNumber())
                .passageTitle(req.getPassageTitle())
                .passageText(req.getPassageText())
                .audioUrl(req.getAudioUrl())
                .imageUrls(req.getImageUrls() != null ? new ArrayList<>(req.getImageUrls()) : new ArrayList<>())
                .passageType(req.getPassageType() != null ? req.getPassageType() : PassageType.ARTICLE)
                .createdBy(creator)
                .build();

        passage = passageRepository.save(passage);
        log.info("Created QuestionPassage id={} code={}", passage.getId(), passage.getPassageCode());
        return questionMapper.toPassageResponse(passage);
    }

    @Override
    @Transactional
    public QuestionPassageResponse updatePassage(Long id, UpdatePassageRequest req) {
        QuestionPassage passage = passageRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));

        if (req.getPassageTitle() != null) {
            passage.setPassageTitle(req.getPassageTitle());
        }
        if (req.getPassageText() != null) {
            passage.setPassageText(req.getPassageText());
        }
        if (req.getAudioUrl() != null) {
            passage.setAudioUrl(req.getAudioUrl());
        }
        if (req.getImageUrls() != null) {
            passage.setImageUrls(new ArrayList<>(req.getImageUrls()));
        }
        if (req.getPassageType() != null) {
            passage.setPassageType(req.getPassageType());
        }

        passage = passageRepository.save(passage);
        log.info("Updated QuestionPassage id={}", passage.getId());
        return questionMapper.toPassageResponse(passage);
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionPassageResponse getPassageById(Long id) {
        QuestionPassage passage = passageRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        return questionMapper.toPassageResponse(passage);
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionPassageDetailResponse getPassageDetail(Long id) {
        QuestionPassage passage = passageRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        List<Question> questions = questionRepository.findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(id);
        return questionMapper.toPassageDetailResponse(passage, questions);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<QuestionPassageResponse> filterPassages(PassageFilterRequest filter, Pageable pageable) {
        Specification<QuestionPassage> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("isDeleted")));

            if (filter.getPartNumber() != null) {
                predicates.add(cb.equal(root.get("partNumber"), filter.getPartNumber()));
            }
            if (filter.getPassageType() != null) {
                predicates.add(cb.equal(root.get("passageType"), filter.getPassageType()));
            }
            if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
                String kw = "%" + filter.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("passageCode")), kw),
                        cb.like(cb.lower(root.get("passageTitle")), kw),
                        cb.like(cb.lower(root.get("passageText")), kw)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return passageRepository.findAll(spec, pageable).map(questionMapper::toPassageResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionPassageResponse> getPassagesByPart(Short partNumber) {
        return passageRepository.findByPartNumberAndIsDeletedFalse(partNumber)
                .stream()
                .map(questionMapper::toPassageResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deletePassage(Long id) {
        QuestionPassage passage = passageRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        passage.setDeleted(true);
        passageRepository.save(passage);

        // Cascade soft delete associated questions
        List<Question> associatedQuestions = questionRepository.findByPassageIdAndIsDeletedFalseOrderByQuestionNumberInPartAsc(id);
        if (!associatedQuestions.isEmpty()) {
            associatedQuestions.forEach(q -> q.setDeleted(true));
            questionRepository.saveAll(associatedQuestions);
            log.info("Soft deleted {} associated questions for passage id={}", associatedQuestions.size(), id);
        }

        log.info("Soft deleted QuestionPassage id={}", id);
    }
}
