package com.phungvanlong.trektoeic.question.service.impl;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.question.entity.QuestionPassage;
import com.phungvanlong.trektoeic.question.enums.PassageType;
import com.phungvanlong.trektoeic.question.mapper.QuestionMapper;
import com.phungvanlong.trektoeic.question.repository.QuestionPassageRepository;
import com.phungvanlong.trektoeic.question.service.QuestionPassageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
        if (passageCode == null || passageCode.trim().isEmpty()) {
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
    @Transactional(readOnly = true)
    public QuestionPassageResponse getPassageById(Long id) {
        QuestionPassage passage = passageRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        return questionMapper.toPassageResponse(passage);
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
        QuestionPassage passage = passageRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        passage.setDeleted(true);
        passageRepository.save(passage);
        log.info("Soft deleted QuestionPassage id={}", id);
    }
}
