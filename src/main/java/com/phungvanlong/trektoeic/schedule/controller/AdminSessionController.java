package com.phungvanlong.trektoeic.schedule.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableClassroomDto;
import com.phungvanlong.trektoeic.schedule.dto.response.AvailableTeacherDto;
import com.phungvanlong.trektoeic.schedule.dto.response.ScheduledSessionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.schedule.dto.request.AssignSubstituteRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.CancelSessionRequest;
import com.phungvanlong.trektoeic.schedule.dto.request.RescheduleSessionRequest;
import com.phungvanlong.trektoeic.schedule.service.SessionCoordinationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping({"/api/v1/admin/sessions", "/admin/sessions"})
@RequiredArgsConstructor
@Tag(name = "Admin Sessions Coordination", description = "Endpoints for Teacher Substitution, Rescheduling and Make-up Sessions (LH-M02)")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSessionController {

    private final SessionCoordinationService sessionCoordinationService;

    @GetMapping("/{sessionId}/available-teachers")
    @Operation(summary = "Get available teachers for substitution without schedule conflicts")
    public ResponseEntity<ApiResponse<List<AvailableTeacherDto>>> getAvailableTeachers(
            @PathVariable Long sessionId
    ) {
        List<AvailableTeacherDto> teachers = sessionCoordinationService.getAvailableTeachersForSession(sessionId);
        return ResponseEntity.ok(ApiResponse.success(teachers));
    }

    @GetMapping("/available-classrooms")
    @Operation(summary = "Get available physical classrooms without schedule conflicts")
    public ResponseEntity<ApiResponse<List<AvailableClassroomDto>>> getAvailableClassrooms(
            @RequestParam(required = false) String campus,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam(required = false) Integer minCapacity
    ) {
        List<AvailableClassroomDto> rooms = sessionCoordinationService.getAvailableClassrooms(
                campus, date, startTime, endTime, minCapacity
        );
        return ResponseEntity.ok(ApiResponse.success(rooms));
    }

    @PostMapping("/{sessionId}/substitute")
    @Operation(summary = "Assign a substitute teacher for a session (LH-M02)")
    public ResponseEntity<ApiResponse<ScheduledSessionResponse>> assignSubstitute(
            @PathVariable Long sessionId,
            @Valid @RequestBody AssignSubstituteRequest request
    ) {
        ScheduledSessionResponse response = sessionCoordinationService.assignSubstitute(sessionId, request);
        return ResponseEntity.ok(ApiResponse.success("Phân công giảng viên dạy thay thành công", response));
    }

    @PostMapping("/{sessionId}/reschedule")
    @Operation(summary = "Reschedule or arrange makeup session with conflict prevention (LH-M02)")
    public ResponseEntity<ApiResponse<ScheduledSessionResponse>> rescheduleSession(
            @PathVariable Long sessionId,
            @Valid @RequestBody RescheduleSessionRequest request
    ) {
        ScheduledSessionResponse response = sessionCoordinationService.rescheduleSession(sessionId, request);
        return ResponseEntity.ok(ApiResponse.success("Điều chỉnh lịch học / xếp học bù thành công", response));
    }

    @PostMapping("/{sessionId}/cancel")
    @Operation(summary = "Cancel a scheduled session with reason")
    public ResponseEntity<ApiResponse<ScheduledSessionResponse>> cancelSession(
            @PathVariable Long sessionId,
            @RequestBody(required = false) CancelSessionRequest request
    ) {
        CancelSessionRequest req = request != null ? request : new CancelSessionRequest();
        ScheduledSessionResponse response = sessionCoordinationService.cancelSession(sessionId, req);
        return ResponseEntity.ok(ApiResponse.success("Báo nghỉ ca học thành công", response));
    }
}
