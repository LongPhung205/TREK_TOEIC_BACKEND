package com.phungvanlong.trektoeic.course.service.impl;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.dto.request.CreateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.response.CurriculumLessonResponse;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.repository.CurriculumLessonRepository;
import com.phungvanlong.trektoeic.course.service.CurriculumService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CurriculumServiceImpl implements CurriculumService {

    private final CurriculumLessonRepository curriculumLessonRepository;
    private final CourseRepository courseRepository;

    @Override
    @Transactional(readOnly = true)
    public List<CurriculumLessonResponse> getLessonsByCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new AppException(ErrorCode.COURSE_NOT_FOUND, "Không tìm thấy khóa học với ID: " + courseId);
        }
        return curriculumLessonRepository.findByCourseIdAndIsDeletedFalseOrderBySessionOrderAsc(courseId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public CurriculumLessonResponse getLessonById(Long lessonId) {
        CurriculumLesson lesson = curriculumLessonRepository.findByIdAndIsDeletedFalse(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND, "Không tìm thấy bài học với ID: " + lessonId));
        return mapToResponse(lesson);
    }

    @Override
    public CurriculumLessonResponse createLesson(Long courseId, CreateCurriculumLessonRequest request) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND, "Không tìm thấy khóa học với ID: " + courseId));

        if (curriculumLessonRepository.findByCourseIdAndSessionOrderAndIsDeletedFalse(courseId, request.getSessionOrder()).isPresent()) {
            throw new AppException(ErrorCode.SESSION_ORDER_EXISTED, "Buổi học số " + request.getSessionOrder() + " đã tồn tại trong khóa học này");
        }

        CurriculumLesson lesson = CurriculumLesson.builder()
                .course(course)
                .sessionOrder(request.getSessionOrder())
                .lessonTitle(request.getLessonTitle().trim())
                .targetSkills(request.getTargetSkills().trim().toUpperCase())
                .lessonContent(request.getLessonContent())
                .materialsUrl(request.getMaterialsUrl())
                .audioMaterialsUrl(request.getAudioMaterialsUrl())
                .build();

        CurriculumLesson saved = curriculumLessonRepository.save(lesson);
        return mapToResponse(saved);
    }

    @Override
    public CurriculumLessonResponse updateLesson(Long lessonId, UpdateCurriculumLessonRequest request) {
        CurriculumLesson lesson = curriculumLessonRepository.findByIdAndIsDeletedFalse(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND, "Không tìm thấy bài học với ID: " + lessonId));

        // If session order changed, verify no conflict
        if (!lesson.getSessionOrder().equals(request.getSessionOrder())) {
            curriculumLessonRepository.findByCourseIdAndSessionOrderAndIsDeletedFalse(lesson.getCourse().getId(), request.getSessionOrder())
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(lessonId)) {
                            throw new AppException(ErrorCode.SESSION_ORDER_EXISTED, "Buổi học số " + request.getSessionOrder() + " đã tồn tại trong khóa học này");
                        }
                    });
            lesson.setSessionOrder(request.getSessionOrder());
        }

        lesson.setLessonTitle(request.getLessonTitle().trim());
        lesson.setTargetSkills(request.getTargetSkills().trim().toUpperCase());
        lesson.setLessonContent(request.getLessonContent());
        lesson.setMaterialsUrl(request.getMaterialsUrl());
        lesson.setAudioMaterialsUrl(request.getAudioMaterialsUrl());

        CurriculumLesson updated = curriculumLessonRepository.save(lesson);
        return mapToResponse(updated);
    }

    @Override
    public void deleteLesson(Long lessonId) {
        CurriculumLesson lesson = curriculumLessonRepository.findByIdAndIsDeletedFalse(lessonId)
                .orElseThrow(() -> new AppException(ErrorCode.LESSON_NOT_FOUND, "Không tìm thấy bài học với ID: " + lessonId));
        lesson.setDeleted(true);
        curriculumLessonRepository.save(lesson);
    }

    private CurriculumLessonResponse mapToResponse(CurriculumLesson entity) {
        return CurriculumLessonResponse.builder()
                .id(entity.getId())
                .courseId(entity.getCourse().getId())
                .sessionOrder(entity.getSessionOrder())
                .lessonTitle(entity.getLessonTitle())
                .targetSkills(entity.getTargetSkills())
                .lessonContent(entity.getLessonContent())
                .materialsUrl(entity.getMaterialsUrl())
                .audioMaterialsUrl(entity.getAudioMaterialsUrl())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}

