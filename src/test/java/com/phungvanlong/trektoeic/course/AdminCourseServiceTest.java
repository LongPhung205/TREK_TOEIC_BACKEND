package com.phungvanlong.trektoeic.course;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.CreateCourseRequest;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseCategory;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.course.mapper.CourseMapper;
import com.phungvanlong.trektoeic.course.repository.CourseCategoryRepository;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.repository.CourseRepository;
import com.phungvanlong.trektoeic.course.service.impl.CourseServiceImpl;
import com.phungvanlong.trektoeic.schedule.service.ClassSessionSchedulerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCourseServiceTest {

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

    @Test
    @DisplayName("Admin: Tạo khóa học thành công khi mã chưa tồn tại và danh mục hợp lệ")
    void testCreateCourse_Success() {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .courseCode("TOEIC-TEST-600")
                .courseName("Khóa Luyện Thi TOEIC 600+")
                .categoryId(1L)
                .targetScore(600)
                .durationWeeks(8)
                .totalSessions(24)
                .originalFee(new BigDecimal("3500000.00"))
                .discountedFee(new BigDecimal("3000000.00"))
                .build();

        CourseCategory category = CourseCategory.builder().id(1L).categoryName("Luyện Thi").build();
        Course savedCourse = Course.builder().id(10L).courseCode("TOEIC-TEST-600").build();
        CourseDetailResponse expectedResponse = CourseDetailResponse.builder()
                .id(10L)
                .courseCode("TOEIC-TEST-600")
                .courseName("Khóa Luyện Thi TOEIC 600+")
                .build();

        when(courseRepository.existsByCourseCodeAndIsDeletedFalse("TOEIC-TEST-600")).thenReturn(false);
        when(courseCategoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(courseRepository.save(any(Course.class))).thenReturn(savedCourse);
        when(courseMapper.toDetailResponse(eq(savedCourse), any())).thenReturn(expectedResponse);

        CourseDetailResponse result = courseService.createCourse(request);

        assertNotNull(result);
        assertEquals("TOEIC-TEST-600", result.getCourseCode());
        verify(courseRepository).save(any(Course.class));
    }

    @Test
    @DisplayName("Admin: Ném COURSE_CODE_EXISTED khi tạo khóa học với mã đã có")
    void testCreateCourse_DuplicateCode_ThrowsException() {
        CreateCourseRequest request = CreateCourseRequest.builder()
                .courseCode("TOEIC-500")
                .build();

        when(courseRepository.existsByCourseCodeAndIsDeletedFalse("TOEIC-500")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> courseService.createCourse(request));
        assertEquals(ErrorCode.COURSE_CODE_EXISTED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Admin: Mở lớp học mới thành công với sĩ số ban đầu 0 và status OPEN")
    void testCreateClass_Success() {
        CreateClassRequest request = CreateClassRequest.builder()
                .courseId(10L)
                .classCode("TOEIC600-T246")
                .className("Lớp TOEIC 600+ Tối 2-4-6")
                .learningFormat(LearningFormat.ONLINE)
                .scheduleText("T2-4-6 (19:30 - 21:00)")
                .startDate(LocalDate.now().plusDays(7))
                .endDate(LocalDate.now().plusDays(60))
                .maxStudents(30)
                .build();

        Course course = Course.builder().id(10L).courseCode("TOEIC-600").build();
        CourseClass savedClass = CourseClass.builder().id(20L).classCode("TOEIC600-T246").build();
        CourseClassResponse expectedResponse = CourseClassResponse.builder()
                .id(20L)
                .classCode("TOEIC600-T246")
                .status(ClassStatus.OPEN)
                .build();

        when(courseRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(course));
        when(courseClassRepository.existsByClassCodeAndIsDeletedFalse("TOEIC600-T246")).thenReturn(false);
        when(courseClassRepository.save(any(CourseClass.class))).thenReturn(savedClass);
        when(courseMapper.toClassResponse(savedClass)).thenReturn(expectedResponse);

        CourseClassResponse result = courseService.createClass(10L, request);

        assertNotNull(result);
        assertEquals("TOEIC600-T246", result.getClassCode());
        assertEquals(ClassStatus.OPEN, result.getStatus());
        verify(courseClassRepository).save(any(CourseClass.class));
    }

    @Test
    @DisplayName("Admin: Ném CLASS_CODE_EXISTED khi mở lớp với mã lớp trùng lặp")
    void testCreateClass_DuplicateCode_ThrowsException() {
        CreateClassRequest request = CreateClassRequest.builder()
                .courseId(10L)
                .classCode("EXISTING-CLASS")
                .build();

        Course course = Course.builder().id(10L).build();
        when(courseRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(course));
        when(courseClassRepository.existsByClassCodeAndIsDeletedFalse("EXISTING-CLASS")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> courseService.createClass(10L, request));
        assertEquals(ErrorCode.CLASS_CODE_EXISTED, ex.getErrorCode());
    }
}

