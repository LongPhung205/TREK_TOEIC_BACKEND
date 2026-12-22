package com.phungvanlong.trektoeic.course.service;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.dto.request.CreateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.response.CurriculumLessonResponse;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CurriculumLesson;
import com.phungvanlong.trektoeic.course.mapper.CourseMapper;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.repository.CurriculumLessonRepository;
import com.phungvanlong.trektoeic.course.service.impl.CurriculumServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurriculumServiceTest {

    @Mock
    private CurriculumLessonRepository curriculumLessonRepository;

    @Mock
    private CourseRepository courseRepository;

    @Spy
    private CourseMapper courseMapper = org.mapstruct.factory.Mappers.getMapper(CourseMapper.class);

    @InjectMocks
    private CurriculumServiceImpl curriculumService;

    private Course course;
    private CurriculumLesson lesson1;

    @BeforeEach
    void setUp() {
        course = Course.builder()
                .id(1L)
                .courseCode("TOEIC-650")
                .courseName("Khóa Luyện Thi TOEIC 650+")
                .totalSessions(24)
                .build();

        lesson1 = CurriculumLesson.builder()
                .id(10L)
                .course(course)
                .sessionOrder(1)
                .lessonTitle("Buổi 01: Tổng quan Chiến thuật Part 1")
                .targetSkills("PART_1")
                .lessonContent("Nội dung ngữ pháp và từ vựng miêu tả tranh")
                .materialsUrl("https://storage.trektoeic.com/slides/buoi01.pdf")
                .audioMaterialsUrl("https://storage.trektoeic.com/audio/buoi01.mp3")
                .build();
    }

    @Test
    void getLessonsByCourse_Success() {
        when(courseRepository.existsById(1L)).thenReturn(true);
        when(curriculumLessonRepository.findByCourseIdAndIsDeletedFalseOrderBySessionOrderAsc(1L))
                .thenReturn(List.of(lesson1));

        List<CurriculumLessonResponse> responses = curriculumService.getLessonsByCourse(1L);

        assertNotNull(responses);
        assertEquals(1, responses.size());
        assertEquals("Buổi 01: Tổng quan Chiến thuật Part 1", responses.get(0).getLessonTitle());
        assertEquals(1, responses.get(0).getSessionOrder());
    }

    @Test
    void getLessonsByCourse_CourseNotFound() {
        when(courseRepository.existsById(99L)).thenReturn(false);

        AppException ex = assertThrows(AppException.class, () -> curriculumService.getLessonsByCourse(99L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createLesson_Success() {
        CreateCurriculumLessonRequest req = CreateCurriculumLessonRequest.builder()
                .sessionOrder(2)
                .lessonTitle("Buổi 02: Bẫy câu hỏi Part 2")
                .targetSkills("PART_2")
                .lessonContent("Chiến lược loại trừ đáp án đồng âm")
                .build();

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(curriculumLessonRepository.findByCourseIdAndSessionOrderAndIsDeletedFalse(1L, 2))
                .thenReturn(Optional.empty());
        when(curriculumLessonRepository.save(any(CurriculumLesson.class)))
                .thenAnswer(inv -> {
                    CurriculumLesson arg = inv.getArgument(0);
                    arg.setId(11L);
                    return arg;
                });

        CurriculumLessonResponse res = curriculumService.createLesson(1L, req);

        assertNotNull(res);
        assertEquals(11L, res.getId());
        assertEquals("Buổi 02: Bẫy câu hỏi Part 2", res.getLessonTitle());
        assertEquals(2, res.getSessionOrder());
    }

    @Test
    void createLesson_SessionOrderConflict() {
        CreateCurriculumLessonRequest req = CreateCurriculumLessonRequest.builder()
                .sessionOrder(1)
                .lessonTitle("Buổi 01 trùng")
                .targetSkills("PART_1")
                .build();

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(curriculumLessonRepository.findByCourseIdAndSessionOrderAndIsDeletedFalse(1L, 1))
                .thenReturn(Optional.of(lesson1));

        AppException ex = assertThrows(AppException.class, () -> curriculumService.createLesson(1L, req));
        assertEquals(ErrorCode.SESSION_ORDER_EXISTED, ex.getErrorCode());
    }

    @Test
    void updateLesson_Success() {
        UpdateCurriculumLessonRequest req = UpdateCurriculumLessonRequest.builder()
                .sessionOrder(1)
                .lessonTitle("Buổi 01: Cập nhật tiêu đề")
                .targetSkills("PART_1")
                .materialsUrl("https://storage.trektoeic.com/slides/buoi01_v2.pdf")
                .build();

        when(curriculumLessonRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(lesson1));
        when(curriculumLessonRepository.save(any(CurriculumLesson.class))).thenReturn(lesson1);

        CurriculumLessonResponse res = curriculumService.updateLesson(10L, req);

        assertNotNull(res);
        assertEquals("Buổi 01: Cập nhật tiêu đề", lesson1.getLessonTitle());
        assertEquals("https://storage.trektoeic.com/slides/buoi01_v2.pdf", lesson1.getMaterialsUrl());
    }

    @Test
    void deleteLesson_Success() {
        when(curriculumLessonRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(lesson1));
        when(curriculumLessonRepository.save(any(CurriculumLesson.class))).thenReturn(lesson1);

        curriculumService.deleteLesson(10L);

        verify(curriculumLessonRepository).save(lesson1);
        assertEquals(true, lesson1.isDeleted());
    }
}

