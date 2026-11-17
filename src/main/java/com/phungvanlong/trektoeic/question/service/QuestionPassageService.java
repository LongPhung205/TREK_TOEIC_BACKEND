package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.request.PassageFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface QuestionPassageService {

    QuestionPassageResponse createPassage(CreatePassageRequest req, Long accountId);

    QuestionPassageResponse updatePassage(Long id, UpdatePassageRequest req);

    QuestionPassageResponse getPassageById(Long id);

    QuestionPassageDetailResponse getPassageDetail(Long id);

    Page<QuestionPassageResponse> filterPassages(PassageFilterRequest filter, Pageable pageable);

    List<QuestionPassageResponse> getPassagesByPart(Short partNumber);

    void deletePassage(Long id);
}
