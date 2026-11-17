package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.request.CreatePassageRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionPassageResponse;

import java.util.List;

public interface QuestionPassageService {

    QuestionPassageResponse createPassage(CreatePassageRequest req, Long accountId);

    QuestionPassageResponse getPassageById(Long id);

    List<QuestionPassageResponse> getPassagesByPart(Short partNumber);

    void deletePassage(Long id);
}
