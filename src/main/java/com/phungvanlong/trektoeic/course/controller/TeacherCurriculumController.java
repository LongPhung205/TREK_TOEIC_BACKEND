package com.phungvanlong.trektoeic.course.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.course.dto.request.CreateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateCurriculumLessonRequest;
import com.phungvanlong.trektoeic.course.dto.response.CurriculumLessonResponse;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.CurriculumService;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/curriculum", "/curriculum", "/api/curriculum"})
@RequiredArgsConstructor
@Tag(name = "Curriculum & Syllabus Management", description = "Các API Quản lý khung 24 buổi học, slide bài giảng và audio nghe TOEIC (KH02)")
public class TeacherCurriculumController {

    private final CurriculumService curriculumService;
    private final CourseClassRepository courseClassRepository;

    @GetMapping({"/courses/{courseId}", "/api/v1/teacher/classes/{courseId}/curriculum", "/teacher/classes/{courseId}/curriculum"})
    @Operation(summary = "Lấy danh sách các buổi học theo lộ trình khóa học hoặc lớp học")
    public ResponseEntity<ApiResponse<List<CurriculumLessonResponse>>> getLessonsByCourseOrClass(@PathVariable Long courseId) {
        Long targetCourseId = courseId;
        // Check if courseId is actually a classId
        CourseClass courseClass = courseClassRepository.findById(courseId).orElse(null);
        if (courseClass != null && courseClass.getCourse() != null) {
            targetCourseId = courseClass.getCourse().getId();
        }

        List<CurriculumLessonResponse> lessons = curriculumService.getLessonsByCourse(targetCourseId);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách bài học thành công", lessons));
    }

    @GetMapping("/lessons/{lessonId}")
    @Operation(summary = "Lấy thông tin chi tiết một buổi học theo ID")
    public ResponseEntity<ApiResponse<CurriculumLessonResponse>> getLessonById(@PathVariable Long lessonId) {
        CurriculumLessonResponse lesson = curriculumService.getLessonById(lessonId);
        return ResponseEntity.ok(ApiResponse.success(lesson));
    }

    @PostMapping("/courses/{courseId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'ACADEMIC')")
    @Operation(summary = "Thêm mới một buổi học vào lộ trình khóa học (KH-M01)")
    public ResponseEntity<ApiResponse<CurriculumLessonResponse>> createLesson(
        @PathVariable Long courseId,
        @Valid @RequestBody CreateCurriculumLessonRequest request
    ) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(courseId).orElse(null);
        Long targetCourseId = courseClass != null && courseClass.getCourse() != null
            ? courseClass.getCourse().getId() : courseId;
        requireTeacherCourseAccess(targetCourseId);
        CurriculumLessonResponse created = curriculumService.createLesson(targetCourseId, request);
        return ResponseEntity.ok(ApiResponse.success("Thêm buổi học mới thành công", created));
    }

    @PutMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'ACADEMIC')")
    @Operation(summary = "Cập nhật thông tin bài học và tài liệu (KH-M01)")
    public ResponseEntity<ApiResponse<CurriculumLessonResponse>> updateLesson(
        @PathVariable Long lessonId,
        @Valid @RequestBody UpdateCurriculumLessonRequest request
    ) {
        CurriculumLessonResponse current = curriculumService.getLessonById(lessonId);
        requireTeacherCourseAccess(current.getCourseId());
        CurriculumLessonResponse updated = curriculumService.updateLesson(lessonId, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật bài học thành công", updated));
    }

    @DeleteMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC')")
    @Operation(summary = "Xóa mềm buổi học khỏi lộ trình")
    public ResponseEntity<ApiResponse<Void>> deleteLesson(@PathVariable Long lessonId) {
        curriculumService.deleteLesson(lessonId);
        return ResponseEntity.ok(ApiResponse.success("Xóa bài học thành công", null));
    }

    private void requireTeacherCourseAccess(Long courseId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean teacher = authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_TEACHER".equals(authority.getAuthority()));
        boolean adminOrAcademic = authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())
                || "ROLE_ACADEMIC".equals(authority.getAuthority()));
        if (!teacher || adminOrAcademic) return;

        Long teacherId = SecurityUtils.getCurrentUserId();
        boolean assignedToCourse = courseClassRepository.findByTeacherIdAndIsDeletedFalseOrderByStartDateAsc(teacherId)
            .stream()
            .anyMatch(courseClass -> courseClass.getCourse() != null
                && courseId.equals(courseClass.getCourse().getId()));
        if (!assignedToCourse) {
            throw new AccessDeniedException("You are not assigned to a class for this course");
        }
    }
}
