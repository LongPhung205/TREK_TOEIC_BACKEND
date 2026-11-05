package com.phungvanlong.trektoeic.account.controller;

import com.phungvanlong.trektoeic.account.dto.response.AdminClassCapacityResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminDashboardStatsResponse;
import com.phungvanlong.trektoeic.account.dto.response.AdminRecentEnrollmentResponse;
import com.phungvanlong.trektoeic.account.service.AdminDashboardService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST Controller for Admin Central Dashboard (KPIs, Recent Enrollments, Class Capacities).
 */
@RestController
@RequestMapping({"/api/v1/admin/dashboard", "/admin/dashboard"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Central Dashboard", description = "Các API Thống kê & Tổng quan điều hành dành cho Quản trị viên")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @GetMapping("/stats")
    @Operation(summary = "Lấy thống kê KPI tổng quan hệ thống")
    public ResponseEntity<ApiResponse<AdminDashboardStatsResponse>> getDashboardStats() {
        AdminDashboardStatsResponse stats = adminDashboardService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success("Lấy thống kê tổng quan thành công", stats));
    }

    @GetMapping("/recent-enrollments")
    @Operation(summary = "Lấy danh sách đơn đăng ký giữ chỗ mới nhất")
    public ResponseEntity<ApiResponse<List<AdminRecentEnrollmentResponse>>> getRecentEnrollments() {
        List<AdminRecentEnrollmentResponse> list = adminDashboardService.getRecentEnrollments();
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách đơn đăng ký gần đây thành công", list));
    }

    @GetMapping("/class-capacities")
    @Operation(summary = "Lấy báo cáo sức chứa và tỷ lệ lấp đầy các lớp học")
    public ResponseEntity<ApiResponse<List<AdminClassCapacityResponse>>> getClassCapacities() {
        List<AdminClassCapacityResponse> list = adminDashboardService.getClassCapacities();
        return ResponseEntity.ok(ApiResponse.success("Lấy báo cáo sức chứa lớp học thành công", list));
    }
}
