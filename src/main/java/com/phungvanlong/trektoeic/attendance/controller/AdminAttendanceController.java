package com.phungvanlong.trektoeic.attendance.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceAdjustmentResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.AttendanceRecordDetailResponse;
import com.phungvanlong.trektoeic.attendance.dto.response.TeachingShiftResponse;
import com.phungvanlong.trektoeic.attendance.entity.*;
import com.phungvanlong.trektoeic.attendance.enums.ApprovalStatus;
import com.phungvanlong.trektoeic.attendance.enums.AttendanceRecordStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftStatus;
import com.phungvanlong.trektoeic.attendance.enums.ShiftType;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.attendance.dto.request.RejectAdjustmentRequest;
import com.phungvanlong.trektoeic.attendance.mapper.AttendanceMapper;
import com.phungvanlong.trektoeic.attendance.repository.AttendanceRecordRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import com.phungvanlong.trektoeic.classroom.repository.CampusRepository;
import com.phungvanlong.trektoeic.schedule.entity.ScheduledSession;
import com.phungvanlong.trektoeic.schedule.enums.SessionStatus;
import com.phungvanlong.trektoeic.schedule.repository.ScheduledSessionRepository;
import com.phungvanlong.trektoeic.attendance.repository.TeachingShiftRepository;
import com.phungvanlong.trektoeic.attendance.service.AdminAttendanceService;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping({"/api/v1/admin/attendance", "/admin/attendance"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Attendance Operations", description = "Quản trị chấm công toàn trung tâm, thẩm định đơn giải trình và xuất báo cáo (CC04)")
public class AdminAttendanceController {

    private final AdminAttendanceService adminAttendanceService;
    private final TeachingShiftRepository teachingShiftRepository;
    private final AttendanceMapper attendanceMapper;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AccountRepository accountRepository;
    private final ScheduledSessionRepository scheduledSessionRepository;
    private final CampusRepository campusRepository;

    @GetMapping("/calendar/teachers")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCalendarTeachers() {
        List<Map<String, Object>> teachers = accountRepository.findAllTeachersForAttendance().stream()
                .map(account -> Map.<String, Object>of(
                        "teacherId", account.getId(),
                        "teacherName", account.getUserProfile() != null && account.getUserProfile().getFullName() != null
                                ? account.getUserProfile().getFullName() : account.getEmail(),
                        "avatarUrl", account.getUserProfile() != null && account.getUserProfile().getAvatarUrl() != null
                                ? account.getUserProfile().getAvatarUrl() : ""))
                .toList();
        return ResponseEntity.ok(ApiResponse.success(teachers));
    }

    @GetMapping("/calendar")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<TeachingShiftResponse>>> getCalendarShifts(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toTime,
            @RequestParam(required = false) Long campusId) {
        if (toTime.isBefore(fromTime) || toTime.isAfter(fromTime.plusMonths(1).plusDays(1))) {
            throw new IllegalArgumentException("Invalid attendance calendar range");
        }
        List<TeachingShiftResponse> shifts = new ArrayList<>(teachingShiftRepository
                .findAdminCalendarShifts(fromTime, toTime, campusId).stream()
                .map(shift -> attendanceMapper.toShiftResponse(shift,
                        attendanceRecordRepository.findByShiftId(shift.getId())
                                .map(adminAttendanceService::toRecordDetail).orElse(null)))
                .toList());

        // A teaching shift is created only when a teacher opens attendance. Show scheduled
        // lessons as well, so teachers who have not checked in still appear on the calendar.
        Set<Long> existingSessionIds = shifts.stream().map(TeachingShiftResponse::getClassSessionId)
                .filter(id -> id != null).collect(Collectors.toSet());
        List<CampusEntity> campuses = campusRepository.findByIsDeletedFalseOrderByNameAsc();
        Map<String, CampusEntity> campusesByCode = campuses.stream()
                .collect(Collectors.toMap(CampusEntity::getCode, Function.identity(), (first, second) -> first));
        CampusEntity defaultCampus = campuses.isEmpty() ? null : campuses.get(0);
        for (ScheduledSession session : scheduledSessionRepository.findWeeklySessionsWithDetails(
                fromTime.toLocalDate(), toTime.toLocalDate(), null)) {
            if (session.getTeacher() == null || session.getStatus() == SessionStatus.CANCELLED
                    || existingSessionIds.contains(session.getId())) {
                continue;
            }
            CampusEntity campus = session.getClassroom() == null ? defaultCampus
                    : campusesByCode.getOrDefault(session.getClassroom().getCampus(), defaultCampus);
            if (campusId != null && (campus == null || !campusId.equals(campus.getId()))) {
                continue;
            }
            String teacherName = session.getTeacher().getUserProfile() != null
                    && session.getTeacher().getUserProfile().getFullName() != null
                    ? session.getTeacher().getUserProfile().getFullName() : session.getTeacher().getEmail();
            shifts.add(attendanceMapper.toScheduledShiftResponse(
                    -session.getId(),
                    String.format("SFT-%s-%d-%d", session.getSessionDate().format(DateTimeFormatter.BASIC_ISO_DATE),
                            session.getTeacher().getId(), session.getId()),
                    session.getTeacher().getId(), teacherName,
                    campus == null ? null : campus.getId(), campus == null ? null : campus.getName(),
                    session.getClassroom() == null ? null : session.getClassroom().getCode(),
                    LocalDateTime.of(session.getSessionDate(), session.getStartTime()),
                    LocalDateTime.of(session.getSessionDate(), session.getEndTime()),
                    ShiftType.OFFLINE, ShiftStatus.SCHEDULED, session.getId(),
                    session.getCourseClass().getId(), session.getCourseClass().getClassCode(),
                    session.getCourseClass().getClassName(), session.getSessionNumber()));
        }
        shifts.sort(Comparator.comparing(TeachingShiftResponse::getScheduledStartTime)
                .thenComparing(TeachingShiftResponse::getTeacherId));
        return ResponseEntity.ok(ApiResponse.success(shifts));
    }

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
            @RequestParam(required = false) AttendanceRecordStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toTime
    ) {
        byte[] excelBytes = adminAttendanceService.exportAttendanceReportExcel(campusId, teacherId, status, fromTime, toTime);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Bao_cao_cham_cong.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }
}
