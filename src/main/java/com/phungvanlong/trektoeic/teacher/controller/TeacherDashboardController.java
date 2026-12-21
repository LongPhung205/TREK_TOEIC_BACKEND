package com.phungvanlong.trektoeic.teacher.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherClassSummaryResponse;
import com.phungvanlong.trektoeic.teacher.dto.response.TeacherDashboardOverviewResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.teacher.service.TeacherDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping({"/api/v1/teacher/dashboard", "/teacher/dashboard"})
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
@Tag(name = "Teacher Central Dashboard", description = "Các API Thống kê, Lịch giảng dạy & Lớp học phụ trách dành cho Giảng viên (KH01)")
public class TeacherDashboardController {

    private final TeacherDashboardService teacherDashboardService;

    @GetMapping({"", "/overview"})
    @Operation(summary = "Lấy dữ liệu tổng quan Dashboard giảng viên (KPIs, lịch hôm nay, lớp học phụ trách)")
    public ResponseEntity<ApiResponse<TeacherDashboardOverviewResponse>> getTeacherOverview() {
        Long teacherId = SecurityUtils.getCurrentUserId();
        TeacherDashboardOverviewResponse overview = teacherDashboardService.getTeacherOverview(teacherId);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("teacher.get_overview_success"), overview));
    }

    @GetMapping("/classes")
    @Operation(summary = "Lấy danh sách các lớp học giảng viên đang phụ trách")
    public ResponseEntity<ApiResponse<List<TeacherClassSummaryResponse>>> getTeacherClasses() {
        Long teacherId = SecurityUtils.getCurrentUserId();
        List<TeacherClassSummaryResponse> classes = teacherDashboardService.getTeacherClasses(teacherId);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("teacher.get_classes_success"), classes));
    }

    @GetMapping("/schedule")
    @Operation(summary = "Lấy lịch giảng dạy cá nhân của giảng viên trong khoảng thời gian")
    public ResponseEntity<ApiResponse<List<ScheduledSessionResponse>>> getTeacherSchedule(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        List<ScheduledSessionResponse> schedule = teacherDashboardService.getTeacherSchedule(teacherId, startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("teacher.get_schedule_success"), schedule));
    }
}
