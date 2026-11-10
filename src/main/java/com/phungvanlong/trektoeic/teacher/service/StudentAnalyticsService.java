package com.phungvanlong.trektoeic.teacher.service;

import com.phungvanlong.trektoeic.teacher.dto.request.CreateEvaluationRequest;
import com.phungvanlong.trektoeic.teacher.dto.response.StudentAnalyticsResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.StudentEvaluationResponse;

import java.util.List;

public interface StudentAnalyticsService {

    StudentAnalyticsResponse getStudentAnalytics(Long classId, Long studentId);

    StudentEvaluationResponse createEvaluation(Long teacherId, CreateEvaluationRequest request);

    List<StudentEvaluationResponse> getEvaluations(Long classId, Long studentId);
}

