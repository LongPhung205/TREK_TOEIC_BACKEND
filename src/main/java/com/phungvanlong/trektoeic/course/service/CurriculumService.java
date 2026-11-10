package com.phungvanlong.trektoeic.course.service;

import com.phungvanlong.trektoeic.course.dto.request.CreateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.response.CurriculumLessonResponse;

import java.util.List;

public interface CurriculumService {

    List<CurriculumLessonResponse> getLessonsByCourse(Long courseId);

    CurriculumLessonResponse getLessonById(Long lessonId);

    CurriculumLessonResponse createLesson(Long courseId, CreateCurriculumLessonRequest request);

    CurriculumLessonResponse updateLesson(Long lessonId, UpdateCurriculumLessonRequest request);

    void deleteLesson(Long lessonId);
}

