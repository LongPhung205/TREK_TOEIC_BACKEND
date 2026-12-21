package com.phungvanlong.trektoeic.course.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.storage.FileStorageService;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.CreateCourseRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateCourseRequest;
import com.phungvanlong.trektoeic.course.dto.response.CourseClassResponse;
import com.phungvanlong.trektoeic.course.dto.response.CourseDetailResponse;
import com.phungvanlong.trektoeic.course.dto.response.TeacherSummaryResponse;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST Controller for Admin Course and Scheduled Class management.
 */
@RestController
@RequestMapping({"/api/v1/admin/courses", "/admin/courses"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Course Management", description = "Các API Quản trị Khóa học và Lịch mở lớp dành cho Admin")
public class AdminCourseController {

    private final CourseService courseService;
    private final FileStorageService fileStorageService;

    @PostMapping(value = "/upload-banner", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Tải lên ảnh banner khóa học lên MinIO Storage", description = "Tải ảnh JPG/PNG/WEBP tối đa 5MB lên MinIO S3 bucket trek-toeic/courses")
    public ResponseEntity<ApiResponse<String>> uploadBanner(@RequestParam("file") MultipartFile file) {
        String bannerUrl = fileStorageService.uploadFile("courses", file);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.upload_banner_success"), bannerUrl));
    }

    @PostMapping
    @Operation(summary = "Tạo khóa học đào tạo mới")
    public ResponseEntity<ApiResponse<CourseDetailResponse>> createCourse(
            @Valid @RequestBody CreateCourseRequest request) {
        CourseDetailResponse response = courseService.createCourse(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(MessageUtils.getMessage("course.create_course_success"), response));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin khóa học")
    public ResponseEntity<ApiResponse<CourseDetailResponse>> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCourseRequest request) {
        CourseDetailResponse response = courseService.updateCourse(id, request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.update_course_success"), response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa khóa học")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.delete_course_success"), null));
    }

    @PostMapping("/{courseId}/classes")
    @Operation(summary = "Mở và xếp lịch lớp học mới cho khóa học")
    public ResponseEntity<ApiResponse<CourseClassResponse>> createClass(
            @PathVariable Long courseId,
            @Valid @RequestBody CreateClassRequest request) {
        CourseClassResponse response = courseService.createClass(courseId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(MessageUtils.getMessage("course.create_class_success"), response));
    }

    @PutMapping("/classes/{classId}")
    @Operation(summary = "Cập nhật thông tin chi tiết lớp học")
    public ResponseEntity<ApiResponse<CourseClassResponse>> updateClass(
            @PathVariable Long classId,
            @Valid @RequestBody UpdateClassRequest request) {
        CourseClassResponse response = courseService.updateClass(classId, request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.update_class_success"), response));
    }

    @PatchMapping("/classes/{classId}/status")
    @Operation(summary = "Cập nhật trạng thái lớp học (OPEN / FULL / CANCELLED)")
    public ResponseEntity<ApiResponse<CourseClassResponse>> updateClassStatus(
            @PathVariable Long classId,
            @RequestParam ClassStatus status) {
        CourseClassResponse response = courseService.updateClassStatus(classId, status);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.update_class_status_success"), response));
    }

    @DeleteMapping("/classes/{classId}")
    @Operation(summary = "Xóa lớp học")
    public ResponseEntity<ApiResponse<Void>> deleteClass(@PathVariable Long classId) {
        courseService.deleteClass(classId);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("course.delete_class_success"), null));
    }

    @GetMapping("/teachers")
    @Operation(summary = "Lấy danh sách giảng viên đang hoạt động để phân công lớp học")
    public ResponseEntity<ApiResponse<List<TeacherSummaryResponse>>> getActiveTeachers() {
        List<TeacherSummaryResponse> teachers = courseService.getActiveTeachers();
        return ResponseEntity.ok(ApiResponse.success(teachers));
    }
}

