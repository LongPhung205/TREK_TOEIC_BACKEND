package com.phungvanlong.trektoeic.attendance.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.attendance.dto.request.CheckInRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.CheckOutRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SubmitAdjustmentRequest;
import com.phungvanlong.trektoeic.attendance.service.TeacherAttendanceAuthService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.common.util.TrustedClientIpResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/attendance", "/attendance"})
@RequiredArgsConstructor
@Tag(name = "Teacher Attendance Authentication API", description = "Chấm công giáo viên kiến trúc 5 lớp (JWT, WebAuthn Passkey, GPS Geofencing, Network IP, Attendance Service)")
public class TeacherAttendanceAuthController {

    private final TeacherAttendanceAuthService attendanceAuthService;
    private final TrustedClientIpResolver clientIpResolver;

    @Value("${attendance.trusted-proxy-cidrs:}")
    private String trustedProxyCidrs;

    @GetMapping("/shifts/today")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Lấy danh sách ca dạy hôm nay của giáo viên (CC01)")
    public ResponseEntity<ApiResponse<List<TeachingShiftResponse>>> getTodayShifts() {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        List<TeachingShiftResponse> shifts = attendanceAuthService.getTodayShifts(teacherId);
        return ResponseEntity.ok(ApiResponse.success(shifts));
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Thực hiện Check-in ca dạy với xác thực 5 tầng (CC01)")
    public ResponseEntity<ApiResponse<AttendanceRecordDetailResponse>> checkIn(
            @Valid @RequestBody CheckInRequest request,
            HttpServletRequest servletRequest
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        String clientIp = extractClientIp(servletRequest);
        AttendanceRecordDetailResponse response = attendanceAuthService.checkIn(teacherId, request, clientIp);
        return ResponseEntity.ok(ApiResponse.success("Check-in ca dạy thành công", response));
    }

    @PostMapping("/check-out")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Thực hiện Check-out ca dạy với xác thực Passkey & GPS (CC01)")
    public ResponseEntity<ApiResponse<AttendanceRecordDetailResponse>> checkOut(
            @Valid @RequestBody CheckOutRequest request,
            HttpServletRequest servletRequest
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        String clientIp = extractClientIp(servletRequest);
        AttendanceRecordDetailResponse response = attendanceAuthService.checkOut(teacherId, request, clientIp);
        return ResponseEntity.ok(ApiResponse.success("Check-out ca dạy thành công", response));
    }

    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Tra cứu lịch sử chấm công theo tháng (CC03)")
    public ResponseEntity<ApiResponse<List<AttendanceRecordDetailResponse>>> getAttendanceHistory(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        List<AttendanceRecordDetailResponse> history = attendanceAuthService.getAttendanceHistory(teacherId, year, month);
        return ResponseEntity.ok(ApiResponse.success(history));
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Gửi đơn giải trình bổ sung giờ công (CC03 / CC-M01)")
    public ResponseEntity<ApiResponse<AttendanceAdjustmentResponse>> submitAdjustment(
            @Valid @RequestBody SubmitAdjustmentRequest request
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        AttendanceAdjustmentResponse response = attendanceAuthService.submitAdjustment(teacherId, request);
        return ResponseEntity.ok(ApiResponse.success("Đơn giải trình đã được gửi thành công đến Admin", response));
    }

    @GetMapping("/adjustments")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Xem danh sách các đơn giải trình của bản thân (CC03)")
    public ResponseEntity<ApiResponse<List<AttendanceAdjustmentResponse>>> getMyAdjustments() {
        Long teacherId = SecurityUtils.getCurrentUserId();
        if (teacherId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        List<AttendanceAdjustmentResponse> adjustments = attendanceAuthService.getMyAdjustments(teacherId);
        return ResponseEntity.ok(ApiResponse.success(adjustments));
    }

    private String extractClientIp(HttpServletRequest request) {
        List<String> trustedCidrs = trustedProxyCidrs == null || trustedProxyCidrs.isBlank()
                ? List.of()
                : List.of(trustedProxyCidrs.split(","));
        return clientIpResolver.resolve(request.getRemoteAddr(), request.getHeader("X-Forwarded-For"), trustedCidrs);
    }
}
