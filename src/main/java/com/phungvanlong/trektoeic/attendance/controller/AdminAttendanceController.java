package com.phungvanlong.trektoeic.attendance.controller;

import com.phungvanlong.trektoeic.attendance.dto.request.RejectAdjustmentRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.enums.ApprovalStatus;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import com.phungvanlong.trektoeic.attendance.service.AdminAttendanceService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping({"/api/v1/admin/attendance", "/admin/attendance"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Attendance Operations", description = "Quản trị chấm công toàn trung tâm, thẩm định đơn giải trình và xuất báo cáo (CC04)")
public class AdminAttendanceController {

    private final AdminAttendanceService adminAttendanceService;

    @GetMapping
    @Operation(summary = "Giám sát dữ liệu chấm công toàn trung tâm (CC04)")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceRecordDetailResponse>>> getAttendanceRecords(
            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) AttendanceRecordStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toTime,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        Page<AttendanceRecordDetailResponse> records = adminAttendanceService.getAttendanceRecords(
                campusId, teacherId, status, fromTime, toTime, pageable
        );
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(records)));
    }

    @GetMapping("/adjustments")
    @Operation(summary = "Danh sách đơn giải trình giờ công cần thẩm định (CC04)")
    public ResponseEntity<ApiResponse<PageResponse<AttendanceAdjustmentResponse>>> getAdjustments(
            @RequestParam(required = false) ApprovalStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        Page<AttendanceAdjustmentResponse> adjustments = adminAttendanceService.getAdjustments(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(adjustments)));
    }

    @PutMapping("/adjustments/{id}/approve")
    @Operation(summary = "Phê duyệt đơn giải trình giờ công (CC04 / CC-M02)")
    public ResponseEntity<ApiResponse<AttendanceAdjustmentResponse>> approveAdjustment(
            @PathVariable Long id
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        if (adminId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        AttendanceAdjustmentResponse response = adminAttendanceService.approveAdjustment(id, adminId);
        return ResponseEntity.ok(ApiResponse.success("Phê duyệt đơn giải trình thành công", response));
    }

    @PutMapping("/adjustments/{id}/reject")
    @Operation(summary = "Từ chối đơn giải trình kèm lý do phản hồi (CC04 / CC-M02)")
    public ResponseEntity<ApiResponse<AttendanceAdjustmentResponse>> rejectAdjustment(
            @PathVariable Long id,
            @Valid @RequestBody RejectAdjustmentRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        if (adminId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        AttendanceAdjustmentResponse response = adminAttendanceService.rejectAdjustment(
                id, adminId, request.getAdminResponseNote()
        );
        return ResponseEntity.ok(ApiResponse.success("Đã từ chối đơn giải trình", response));
    }

    @GetMapping("/export")
    @Operation(summary = "Xuất báo cáo chấm công ra file Excel (CC04)")
    public ResponseEntity<byte[]> exportAttendanceReport(
            @RequestParam(required = false) Long campusId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toTime
    ) {
        byte[] excelBytes = adminAttendanceService.exportAttendanceReportExcel(campusId, teacherId, fromTime, toTime);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Bao_cao_cham_cong.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
}
