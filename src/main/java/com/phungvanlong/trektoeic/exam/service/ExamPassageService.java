package com.phungvanlong.trektoeic.exam.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.exam.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.exam.dto.response.QuestionPassageResponse;
import com.phungvanlong.trektoeic.exam.entity.QuestionPassage;
import com.phungvanlong.trektoeic.exam.enums.PassageType;
import com.phungvanlong.trektoeic.exam.mapper.ExamMapper;
import com.phungvanlong.trektoeic.exam.repository.QuestionPassageRepository;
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
public class ExamPassageService {

    private final QuestionPassageRepository passageRepository;
    private final AccountRepository accountRepository;
    private final ExamMapper examMapper;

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
        return examMapper.toPassageResponse(passage);
    }

    @Transactional(readOnly = true)
    public QuestionPassageResponse getPassageById(Long id) {
        QuestionPassage passage = passageRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        return examMapper.toPassageResponse(passage);
    }

    @Transactional(readOnly = true)
    public List<QuestionPassageResponse> getPassagesByPart(Short partNumber) {
        return passageRepository.findByPartNumberAndIsDeletedFalse(partNumber)
                .stream()
                .map(examMapper::toPassageResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deletePassage(Long id) {
        QuestionPassage passage = passageRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.PASSAGE_NOT_FOUND));
        passage.setDeleted(true);
        passageRepository.save(passage);
        log.info("Soft deleted QuestionPassage id={}", id);
    }
}
