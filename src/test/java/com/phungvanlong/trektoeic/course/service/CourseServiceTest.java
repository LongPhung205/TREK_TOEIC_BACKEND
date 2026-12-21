package com.phungvanlong.trektoeic.course.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.dto.response.CourseCategoryResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseSummaryResponse;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseCategory;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.CourseStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.course.mapper.CourseMapper;
import com.phungvanlong.trektoeic.course.dto.request.CourseFilterRequest;
import com.phungvanlong.trektoeic.course.repository.CourseCategoryRepository;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.service.impl.CourseServiceImpl;
import com.phungvanlong.trektoeic.schedule.service.ClassSessionSchedulerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

        @Mock
        private CourseRepository courseRepository;

        @Mock
        private CourseCategoryRepository courseCategoryRepository;

        @Mock
        private CourseClassRepository courseClassRepository;

        @Mock
        private CourseMapper courseMapper;

        @Mock
        private ClassSessionSchedulerService schedulerService;

        @InjectMocks
        private CourseServiceImpl courseService;

        private Course testCourse;
        private CourseCategory testCategory;
        private CourseClass testClass;

        @BeforeEach
        void setUp() {
                testCategory = CourseCategory.builder()
                                .id(1L)
                                .categoryCode("TOEIC_INTENSIVE")
                                .categoryName("Khóa Luyện Thi Chuyên Sâu")
                                .build();

                testCourse = Course.builder()
                                .id(10L)
                                .category(testCategory)
                                .courseCode("TOEIC-650")
                                .courseName("Luyện Thi TOEIC Bứt Phá 650+")
                                .targetScore(650)
                                .durationWeeks(10)
                                .totalSessions(30)
                                .originalFee(new BigDecimal("4500000.00"))
                                .discountedFee(new BigDecimal("3990000.00"))
                                .status(CourseStatus.ACTIVE)
                                .build();

                testClass = CourseClass.builder()
                                .id(100L)
                                .course(testCourse)
                                .classCode("TOEIC-650-K01")
                                .className("Lớp TOEIC 650 K01")
                                .learningFormat(LearningFormat.ONLINE)
                                .scheduleText("Tối 2-4-6 (19:30 - 21:00)")
                                .startDate(LocalDate.now().plusDays(7))
                                .endDate(LocalDate.now().plusMonths(3))
                                .maxStudents(30)
                                .currentStudents(15)
                                .status(ClassStatus.OPEN)
                                .build();
        }

        @Test
        void testGetAllCategories_Success() {
                when(courseCategoryRepository.findAllByIsDeletedFalse()).thenReturn(List.of(testCategory));
                when(courseMapper.toCategoryResponse(testCategory)).thenReturn(
                                CourseCategoryResponse.builder().id(1L).categoryCode("TOEIC_INTENSIVE")
                                                .categoryName("Khóa Luyện Thi Chuyên Sâu").build());

                List<CourseCategoryResponse> result = courseService.getAllCategories();

                assertNotNull(result);
                assertEquals(1, result.size());
                assertEquals("TOEIC_INTENSIVE", result.get(0).getCategoryCode());
                verify(courseCategoryRepository).findAllByIsDeletedFalse();
        }

        @Test
        void testGetCourseDetail_Success() {
                when(courseRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testCourse));
                when(courseClassRepository.findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(10L))
                                .thenReturn(List.of(testClass));
                when(courseMapper.toDetailResponse(testCourse, List.of(testClass)))
                                .thenReturn(CourseDetailResponse.builder().id(10L).courseCode("TOEIC-650").build());

                CourseDetailResponse result = courseService.getCourseDetail(10L);

                assertNotNull(result);
                assertEquals(10L, result.getId());
                assertEquals("TOEIC-650", result.getCourseCode());
                verify(courseRepository).findByIdAndIsDeletedFalse(10L);
        }

        @Test
        void testGetCourseDetail_NotFound_ThrowsException() {
                when(courseRepository.findByIdAndIsDeletedFalse(999L)).thenReturn(Optional.empty());

                AppException ex = assertThrows(AppException.class, () -> courseService.getCourseDetail(999L));
                assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
        }

        @Test
        void testGetCourseClasses_Success() {
                when(courseRepository.existsById(10L)).thenReturn(true);
                when(courseClassRepository.findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(10L))
                                .thenReturn(List.of(testClass));
                when(courseMapper.toClassResponse(testClass)).thenReturn(
                                CourseClassResponse.builder().id(100L).classCode("TOEIC-650-K01").build());

                List<CourseClassResponse> result = courseService.getCourseClasses(10L);

                assertNotNull(result);
                assertEquals(1, result.size());
                assertEquals("TOEIC-650-K01", result.get(0).getClassCode());
        }

        @Test
        void testGetClassDetail_Success() {
                when(courseClassRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(testClass));
                when(courseMapper.toClassResponse(testClass)).thenReturn(
                                CourseClassResponse.builder().id(100L).classCode("TOEIC-650-K01").build());

                CourseClassResponse result = courseService.getClassDetail(100L);

                assertNotNull(result);
                assertEquals(100L, result.getId());
                assertEquals("TOEIC-650-K01", result.getClassCode());
        }

        @Test
        void testGetClassDetail_NotFound_ThrowsException() {
                when(courseClassRepository.findByIdAndIsDeletedFalse(999L)).thenReturn(Optional.empty());

                AppException ex = assertThrows(AppException.class, () -> courseService.getClassDetail(999L));
                assertEquals(ErrorCode.CLASS_NOT_FOUND, ex.getErrorCode());
        }

    @Test
    void testGetCourses_Success() {
        Page<Course> page = new PageImpl<>(List.of(testCourse));
        List<Object[]> mockCounts = Collections.singletonList(new Object[]{10L, 2L});
        when(courseRepository.findAll(ArgumentMatchers.<Specification<Course>>any(), any(Pageable.class))).thenReturn(page);
        when(courseClassRepository.countOpenClassesByCourseIds(eq(List.of(10L)), eq(ClassStatus.OPEN)))
                .thenReturn(mockCounts);
        when(courseClassRepository.findByCourseIdInAndIsDeletedFalseOrderByStartDateAsc(eq(List.of(10L))))
                .thenReturn(Collections.emptyList());
        when(courseMapper.toSummaryResponse(eq(testCourse), eq(2), anyList())).thenReturn(
                CourseSummaryResponse.builder().id(10L).courseCode("TOEIC-650").openClassesCount(2).classes(Collections.emptyList()).build()
        );

        CourseFilterRequest filter = CourseFilterRequest.builder().page(0).size(10).build();
        PageResponse<CourseSummaryResponse> result = courseService.getCourses(filter);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals(2, result.getContent().get(0).getOpenClassesCount());
    }
}
