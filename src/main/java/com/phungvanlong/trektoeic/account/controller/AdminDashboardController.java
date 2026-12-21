package com.phungvanlong.trektoeic.account.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.account.dto.response.AdminClassCapacityResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminDashboardStatsResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminRecentEnrollmentResponse;
import com.phungvanlong.trektoeic.account.service.AdminDashboardService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.enrollment.dto.response.EnrollmentResponse;
import com.phungvanlong.trektoeic.enrollment.service.EnrollmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

/**
 * REST Controller for Admin Central Dashboard (KPIs, Recent Enrollments, Class Capacities, Enrollment Actions).
 */
@RestController
@RequestMapping({"/api/v1/admin/dashboard", "/admin/dashboard"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Central Dashboard", description = "Các API Thống kê & Tổng quan điều hành dành cho Quản trị viên")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;
    private final EnrollmentService enrollmentService;

    @GetMapping("/stats")
    @Operation(summary = "Lấy thống kê KPI tổng quan hệ thống")
    public ResponseEntity<ApiResponse<AdminDashboardStatsResponse>> getDashboardStats() {
        AdminDashboardStatsResponse stats = adminDashboardService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("admin.get_stats_success"), stats));
    }

    @GetMapping("/recent-enrollments")
    @Operation(summary = "Lấy danh sách đơn đăng ký giữ chỗ mới nhất")
    public ResponseEntity<ApiResponse<List<AdminRecentEnrollmentResponse>>> getRecentEnrollments() {
        List<AdminRecentEnrollmentResponse> list = adminDashboardService.getRecentEnrollments();
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("admin.get_recent_enrollments_success"), list));
    }

    @GetMapping("/class-capacities")
    @Operation(summary = "Lấy báo cáo sức chứa và tỷ lệ lấp đầy các lớp học")
    public ResponseEntity<ApiResponse<List<AdminClassCapacityResponse>>> getClassCapacities() {
        List<AdminClassCapacityResponse> list = adminDashboardService.getClassCapacities();
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("admin.get_class_capacities_success"), list));
    }

    @PostMapping("/enrollments/{enrollmentCode}/confirm-payment")
    @Operation(summary = "Quản trị viên duyệt xác nhận thanh toán cho đơn giữ chỗ")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> confirmPayment(@PathVariable String enrollmentCode) {
        EnrollmentResponse response = enrollmentService.confirmPayment(enrollmentCode);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("admin.confirm_payment_success"), response));
    }

    @PostMapping("/enrollments/{enrollmentCode}/cancel")
    @Operation(summary = "Quản trị viên hủy đơn giữ chỗ và giải phóng sĩ số lớp")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> cancelEnrollment(
            @PathVariable String enrollmentCode,
            @RequestParam(required = false) String reason
    ) {
        EnrollmentResponse response = enrollmentService.cancelEnrollment(enrollmentCode, reason);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("admin.cancel_enrollment_success"), response));
    }
}
