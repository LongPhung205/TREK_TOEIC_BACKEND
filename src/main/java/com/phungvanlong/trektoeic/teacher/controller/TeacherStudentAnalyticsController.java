package com.phungvanlong.trektoeic.teacher.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.teacher.dto.response.StudentAnalyticsResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.StudentEvaluationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.teacher.dto.request.CreateEvaluationRequest;
import com.phungvanlong.trektoeic.teacher.service.StudentAnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/teacher/analytics", "/teacher/analytics", "/api/teacher/analytics"})
@RequiredArgsConstructor
@Tag(name = "Student Progress & Analytics", description = "Các API Phân tích năng lực Part 1-7, biểu đồ tăng điểm và đánh giá định kỳ (KH04)")
public class TeacherStudentAnalyticsController {

    private final StudentAnalyticsService studentAnalyticsService;

    @GetMapping({"/classes/{classId}/students/{studentId}", "/api/v1/teacher/classes/{classId}/analytics/{studentId}", "/teacher/classes/{classId}/analytics/{studentId}"})
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Lấy báo cáo phân tích năng lực chi tiết, biểu đồ Radar Part 1-7 và lịch sử điểm số (KH04)")
    public ResponseEntity<ApiResponse<StudentAnalyticsResponse>> getStudentAnalytics(
            @PathVariable Long classId,
            @PathVariable Long studentId
    ) {
        StudentAnalyticsResponse analytics = studentAnalyticsService.getStudentAnalytics(classId, studentId);
        return ResponseEntity.ok(ApiResponse.success("Lấy dữ liệu phân tích học tập thành công", analytics));
    }

    @PostMapping("/evaluations")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Giáo viên lưu phiếu đánh giá định kỳ giữa kỳ / cuối kỳ cho học viên (KH-M03)")
    public ResponseEntity<ApiResponse<StudentEvaluationResponse>> createEvaluation(
            @Valid @RequestBody CreateEvaluationRequest request
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        StudentEvaluationResponse response = studentAnalyticsService.createEvaluation(teacherId, request);
        return ResponseEntity.ok(ApiResponse.success("Lưu đánh giá học viên thành công", response));
    }

    @GetMapping("/evaluations/classes/{classId}/students/{studentId}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'STUDENT')")
    @Operation(summary = "Lấy lịch sử các đợt đánh giá định kỳ của học viên")
    public ResponseEntity<ApiResponse<List<StudentEvaluationResponse>>> getEvaluations(
            @PathVariable Long classId,
            @PathVariable Long studentId
    ) {
        List<StudentEvaluationResponse> evaluations = studentAnalyticsService.getEvaluations(classId, studentId);
        return ResponseEntity.ok(ApiResponse.success(evaluations));
    }
}

