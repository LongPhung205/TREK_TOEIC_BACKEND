package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.request.CreateGroupedQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionFilterRequest;
import com.phungvanlong.trektoeic.question.dto.request.UpdateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public interface QuestionService {

    QuestionResponse createQuestion(CreateQuestionRequest req, Long accountId);

    QuestionResponse createGroupedQuestion(Long passageId, CreateGroupedQuestionRequest req, Long accountId);

    QuestionResponse updateQuestion(Long id, UpdateQuestionRequest req);

    QuestionResponse getQuestionById(Long id);

    Page<QuestionResponse> filterQuestions(QuestionFilterRequest filter, Pageable pageable);

    List<QuestionResponse> getQuestionsByPassage(Long passageId);

    void deleteQuestion(Long id);

    Map<String, Object> getStats();
}
