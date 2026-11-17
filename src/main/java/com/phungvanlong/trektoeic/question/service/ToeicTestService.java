package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.request.AddTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreatePassageWithQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateRandomTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.RandomTestGenerateRequest;
import com.phungvanlong.trektoeic.question.dto.request.RejectTestRequest;
import com.phungvanlong.trektoeic.question.dto.request.ReorderTestQuestionsRequest;
import com.phungvanlong.trektoeic.question.dto.request.ToeicTestFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateToeicTestRequest;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestDetailResponse;
import com.phungvanlong.trektoeic.question.dto.response.ToeicTestResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ToeicTestService {

    ToeicTestResponse createTest(CreateToeicTestRequest req, Long accountId);

    ToeicTestResponse updateTest(Long id, UpdateToeicTestRequest request);

    ToeicTestResponse getTestById(Long id);

    ToeicTestDetailResponse getTestDetail(Long id);

    Page<ToeicTestResponse> filterTests(ToeicTestFilterRequest filter, Pageable pageable);

    void deleteTest(Long id);

    void assignQuestionsToTest(Long testId, List<Long> questionIds);

    ToeicTestDetailResponse generateRandomTest(Long testId, RandomTestGenerateRequest request);

    ToeicTestDetailResponse createAndGenerateRandomTest(CreateRandomTestRequest request, Long accountId);

    ToeicTestDetailResponse addQuestionsToTest(Long testId, AddTestQuestionsRequest request);

    ToeicTestDetailResponse addSingleQuestion(Long testId, CreateQuestionRequest request, Long accountId);

    ToeicTestDetailResponse addGroupedQuestions(Long testId, CreatePassageWithQuestionsRequest request, Long accountId);

    ToeicTestDetailResponse removeQuestionFromTest(Long testId, Long questionId);

    ToeicTestDetailResponse reorderTestQuestions(Long testId, ReorderTestQuestionsRequest request);

    ToeicTestResponse submitReview(Long testId);

    ToeicTestResponse approveTest(Long testId, Long approverId);

    ToeicTestResponse rejectTest(Long testId, RejectTestRequest request, Long rejectorId);

    ToeicTestResponse publishTest(Long testId);

    ToeicTestResponse archiveTest(Long testId);

    ToeicTestResponse unarchiveTest(Long testId);

    ToeicTestDetailResponse getExamPaperPreview(Long testId);
}
