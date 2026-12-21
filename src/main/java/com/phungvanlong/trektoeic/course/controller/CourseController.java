package com.phungvanlong.trektoeic.course.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.course.dto.request.CourseFilterRequest;
import com.phungvanlong.trektoeic.course.dto.response.CourseCategoryResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseSummaryResponse;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.course.service.CourseService;
import org.springframework.http.ResponseEntity;

import java.util.List;

/**
 * Public REST Controller for Course Catalog (DK01) and Course Details (DK02).
 */
@RestController
@RequestMapping({"/courses", "/api/v1/courses"})
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<CourseCategoryResponse>>> getCategories() {
        List<CourseCategoryResponse> categories = courseService.getAllCategories();
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.get_categories_success"), categories));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CourseSummaryResponse>>> getCourses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Integer targetScore,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) LearningFormat learningFormat,
            @RequestParam(defaultValue = "false") boolean upcomingOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        CourseFilterRequest filter = CourseFilterRequest.builder()
                .keyword(keyword)
                .courseId(courseId)
                .targetScore(targetScore)
                .categoryId(categoryId)
                .learningFormat(learningFormat)
                .upcomingOnly(upcomingOnly)
                .page(page)
                .size(size)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        PageResponse<CourseSummaryResponse> pageResult = courseService.getCourses(filter);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.get_courses_success"), pageResult));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CourseDetailResponse>> getCourseDetail(@PathVariable Long id) {
        CourseDetailResponse detail = courseService.getCourseDetail(id);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.get_course_detail_success"), detail));
    }

    @GetMapping("/{id}/classes")
    public ResponseEntity<ApiResponse<List<CourseClassResponse>>> getCourseClasses(@PathVariable Long id) {
        List<CourseClassResponse> classes = courseService.getCourseClasses(id);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.get_classes_success"), classes));
    }

    @GetMapping("/classes/{classId}")
    public ResponseEntity<ApiResponse<CourseClassResponse>> getClassDetail(@PathVariable Long classId) {
        CourseClassResponse classDetail = courseService.getClassDetail(classId);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.get_classes_success"), classDetail));
    }
}
