package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ToeicTestService {

    ToeicTestResponse createTest(CreateToeicTestRequest req, Long accountId);

    ToeicTestResponse getTestById(Long id);

    ToeicTestDetailResponse getTestDetail(Long id);

    Page<ToeicTestResponse> filterTests(ToeicTestFilterRequest filter, Pageable pageable);

    void deleteTest(Long id);

    void assignQuestionsToTest(Long testId, List<Long> questionIds);
}
