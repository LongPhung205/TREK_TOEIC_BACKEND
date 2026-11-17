package com.phungvanlong.trektoeic.question.service;

import com.phungvanlong.trektoeic.question.dto.request.CreateQuestionRequest;
import com.phungvanlong.trektoeic.question.dto.request.QuestionFilterRequest;
import com.phungvanlong.trektoeic.question.dto.response.QuestionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface QuestionService {

    QuestionResponse createQuestion(CreateQuestionRequest req, Long accountId);

    QuestionResponse getQuestionById(Long id);

    QuestionResponse updateQuestion(Long id, CreateQuestionRequest req);

    void deleteQuestion(Long id);

    Page<QuestionResponse> filterQuestions(QuestionFilterRequest filter, Pageable pageable);

    List<QuestionResponse> getQuestionsByPassage(Long passageId);
}
