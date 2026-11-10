package com.phungvanlong.trektoeic.attendance.controller;

import com.phungvanlong.trektoeic.attendance.dto.request.RecordAttendanceRequest;
import com.phungvanlong.trektoeic.attendance.dto.request.SendWarningAlertRequest;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.ClassRosterResponse;
import com.phungvanlong.trektoeic.attendance.service.AttendanceService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.enrollment.enums.AcademicStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/attendance", "/attendance", "/api/attendance"})
@RequiredArgsConstructor
@Tag(name = "Class Attendance & Roster Tracking", description = "Các API Điểm danh ca dạy, Hồ sơ chuyên cần học viên và Cảnh báo At-Risk (KH03)")
public class TeacherAttendanceController {

    private final AttendanceService attendanceService;

    @GetMapping("/classes/{classId}/roster")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'ACADEMIC')")
    @Operation(summary = "Lấy danh sách hồ sơ học viên, điểm số và chỉ số chuyên cần lớp học (KH03)")
    public ResponseEntity<ApiResponse<ClassRosterResponse>> getClassRoster(@PathVariable Long classId) {
        ClassRosterResponse roster = attendanceService.getClassRoster(classId);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách học viên lớp thành công", roster));
    }

    @GetMapping("/classes/{classId}/sessions/{sessionOrder}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'ACADEMIC')")
    @Operation(summary = "Lấy dữ liệu điểm danh theo buổi học cụ thể")
    public ResponseEntity<ApiResponse<List<AttendanceRecordResponse>>> getSessionAttendance(
            @PathVariable Long classId,
            @PathVariable Integer sessionOrder
    ) {
        List<AttendanceRecordResponse> records = attendanceService.getSessionAttendance(classId, sessionOrder);
        return ResponseEntity.ok(ApiResponse.success(records));
    }

    @PostMapping("/classes/{classId}/record")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'ACADEMIC')")
    @Operation(summary = "Thực hiện điểm danh và tự động tính toán lại tỷ lệ chuyên cần & cảnh báo At-Risk")
    public ResponseEntity<ApiResponse<List<AttendanceRecordResponse>>> recordAttendance(
            @PathVariable Long classId,
            @Valid @RequestBody RecordAttendanceRequest request
    ) {
        Long teacherId = SecurityUtils.getCurrentUserId();
        List<AttendanceRecordResponse> records = attendanceService.recordAttendance(classId, teacherId, request);
        return ResponseEntity.ok(ApiResponse.success("Lưu kết quả điểm danh thành công", records));
    }

    @PostMapping("/classes/{classId}/students/{studentId}/warning")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN', 'ACADEMIC')")
    @Operation(summary = "Gửi thông báo cảnh báo chuyên cần / nguy cơ bỏ học tới học viên")
    public ResponseEntity<ApiResponse<Void>> sendWarningAlert(
            @PathVariable Long classId,
            @PathVariable Long studentId,
            @Valid @RequestBody SendWarningAlertRequest request
    ) {
        attendanceService.sendWarningAlert(classId, studentId, request);
        return ResponseEntity.ok(ApiResponse.success("Gửi cảnh báo học tập thành công", null));
    }

    @PutMapping("/classes/{classId}/students/{studentId}/academic-status")
    @PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC', 'TEACHER')")
    @Operation(summary = "Cập nhật trạng thái học vụ học viên (ACTIVE, SUSPENDED, DROPPED, GRADUATED)")
    public ResponseEntity<ApiResponse<Void>> updateStudentAcademicStatus(
            @PathVariable Long classId,
            @PathVariable Long studentId,
            @RequestParam AcademicStatus newStatus,
            @RequestParam(required = false) String notes
    ) {
        attendanceService.updateStudentAcademicStatus(classId, studentId, newStatus, notes);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái học vụ thành công", null));
    }
}

