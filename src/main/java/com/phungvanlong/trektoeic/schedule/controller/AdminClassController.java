package com.phungvanlong.trektoeic.schedule.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassKpiStatsResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ClassSummaryResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.PreviewScheduleResponse;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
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
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.course.dto.request.CreateClassRequest;
import com.phungvanlong.trektoeic.course.dto.request.UpdateClassRequest;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.enums.LearningFormat;
import com.phungvanlong.trektoeic.schedule.dto.request.ClassFilterRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.PreviewScheduleRequest;
import com.phungvanlong.trektoeic.schedule.service.ClassSessionSchedulerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/admin/classes", "/admin/classes"})
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC')")
@Tag(name = "Admin Class Roster Management", description = "Các API Quản lý danh sách lớp học, Drawer lịch buổi học & Điều phối học vụ (LH01)")
public class AdminClassController {

    private final ClassSessionSchedulerService schedulerService;

    @GetMapping
    @Operation(summary = "Lấy danh sách lớp học có phân trang và bộ lọc")
    public ResponseEntity<ApiResponse<PageResponse<ClassSummaryResponse>>> getClassList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long teacherId,
            @RequestParam(required = false) ClassStatus status,
            @RequestParam(required = false) LearningFormat learningFormat,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "startDate") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("ASC") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        ClassFilterRequest filter = ClassFilterRequest.builder()
                .keyword(keyword)
                .courseId(courseId)
                .teacherId(teacherId)
                .status(status)
                .learningFormat(learningFormat)
                .build();

        PageResponse<ClassSummaryResponse> response = schedulerService.getClassList(filter, pageable);
        return ResponseEntity.ok(ApiResponse.<PageResponse<ClassSummaryResponse>>builder()
                .code(1000)
                .message("Lấy danh sách lớp học thành công")
                .data(response)
                .build());
    }

    @GetMapping("/stats")
    @Operation(summary = "Lấy thống kê 4 thẻ KPI tuyển sinh & lớp học")
    public ResponseEntity<ApiResponse<ClassKpiStatsResponse>> getClassKpiStats() {
        ClassKpiStatsResponse stats = schedulerService.getClassKpiStats();
        return ResponseEntity.ok(ApiResponse.<ClassKpiStatsResponse>builder()
                .code(1000)
                .message("Lấy thống kê lớp học thành công")
                .data(stats)
                .build());
    }

    @GetMapping("/{classId}")
    @Operation(summary = "Lấy chi tiết lớp học kèm khuôn mẫu lịch học tuần")
    public ResponseEntity<ApiResponse<ClassSummaryResponse>> getClassDetail(@PathVariable Long classId) {
        ClassSummaryResponse response = schedulerService.getClassSummary(classId);
        return ResponseEntity.ok(ApiResponse.<ClassSummaryResponse>builder()
                .code(1000)
                .message("Lấy thông tin chi tiết lớp học thành công")
                .data(response)
                .build());
    }

    @GetMapping("/{classId}/sessions")
    @Operation(summary = "Lấy danh sách N buổi học thực tế của lớp (cho Drawer chi tiết)")
    public ResponseEntity<ApiResponse<List<ScheduledSessionResponse>>> getClassSessions(@PathVariable Long classId) {
        List<ScheduledSessionResponse> sessions = schedulerService.getClassSessions(classId);
        return ResponseEntity.ok(ApiResponse.<List<ScheduledSessionResponse>>builder()
                .code(1000)
                .message("Lấy danh sách buổi học thành công")
                .data(sessions)
                .build());
    }

    @PostMapping("/preview-schedule")
    @Operation(summary = "Xem trước lịch học sinh tự động né ngày lễ trước khi mở lớp")
    public ResponseEntity<ApiResponse<PreviewScheduleResponse>> previewSchedule(
            @Valid @RequestBody PreviewScheduleRequest request) {
        PreviewScheduleResponse preview = schedulerService.previewSchedule(request);
        return ResponseEntity.ok(ApiResponse.<PreviewScheduleResponse>builder()
                .code(1000)
                .message("Sinh lịch học xem trước thành công")
                .data(preview)
                .build());
    }

    @PostMapping
    @Operation(summary = "Mở lớp học mới kèm cấu hình lịch tuần (Tự động sinh N buổi học né ngày lễ)")
    public ResponseEntity<ApiResponse<ClassSummaryResponse>> createClass(
            @Valid @RequestBody CreateClassRequest request) {
        ClassSummaryResponse created = schedulerService.createClassWithSchedule(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.<ClassSummaryResponse>builder()
                .code(1000)
                .message("Mở lớp học mới và xếp lịch thành công")
                .data(created)
                .build());
    }

    @GetMapping("/next-code")
    @Operation(summary = "Suggest the next class code for a course")
    public ResponseEntity<ApiResponse<String>> getNextClassCode(@RequestParam Long courseId) {
        String classCode = schedulerService.getNextClassCode(courseId);
        return ResponseEntity.ok(ApiResponse.<String>builder()
                .code(1000)
                .message("Suggested next class code")
                .data(classCode)
                .build());
    }

    @PutMapping("/{classId}")
    @Operation(summary = "Cập nhật thông tin lớp học và tái tạo lịch học")
    public ResponseEntity<ApiResponse<ClassSummaryResponse>> updateClass(
            @PathVariable Long classId,
            @Valid @RequestBody UpdateClassRequest request) {
        ClassSummaryResponse updated = schedulerService.updateClassWithSchedule(classId, request);
        return ResponseEntity.ok(ApiResponse.<ClassSummaryResponse>builder()
                .code(1000)
                .message("Cập nhật lớp học thành công")
                .data(updated)
                .build());
    }

    @PatchMapping("/{classId}/status")
    @Operation(summary = "Cập nhật trạng thái lớp học (OPEN, FULL, IN_PROGRESS, CLOSED)")
    public ResponseEntity<ApiResponse<Void>> updateClassStatus(
            @PathVariable Long classId,
            @RequestParam ClassStatus status) {
        schedulerService.updateClassStatus(classId, status);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .code(1000)
                .message("Cập nhật trạng thái lớp học thành công")
                .build());
    }

    @DeleteMapping("/{classId}")
    @Operation(summary = "Xóa mềm lớp học")
    public ResponseEntity<ApiResponse<Void>> deleteClass(@PathVariable Long classId) {
        schedulerService.deleteClass(classId);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .code(1000)
                .message("Xóa lớp học thành công")
                .build());
    }
}
