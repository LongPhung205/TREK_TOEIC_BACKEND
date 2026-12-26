package com.phungvanlong.trektoeic.learning.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest;
import com.phungvanlong.trektoeic.learning.dto.request.StartRemediationPlanDayRequest;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanSessionStartResponse;
import com.phungvanlong.trektoeic.learning.service.RemediationPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.phungvanlong.trektoeic.learning.dto.response.AvailabilityPreviewResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanBaselineResponse;

@RestController
@RequestMapping({"/exam/learning-plans", "/api/v1/exam/learning-plans", "/api/exam/learning-plans"})
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT')")
@Tag(name = "Student Learning Plans")
public class RemediationPlanController {

    private final RemediationPlanService remediationPlanService;

    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','STUDENT')")
    @PostMapping("/agent/availability-preview")
    public ResponseEntity<ApiResponse<AvailabilityPreviewResponse>> previewAvailability(@RequestBody java.util.Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(remediationPlanService.previewAvailability(body.getOrDefault("message", ""), body.getOrDefault("history", ""))));
    }

    @GetMapping("/baseline")
    public ResponseEntity<ApiResponse<PlanBaselineResponse>> getBaseline() {
        return ResponseEntity.ok(ApiResponse.success(remediationPlanService.getBaseline()));
    }

    @GetMapping("/my")
    @Operation(summary = "Láº¥y cÃ¡c lá»™ trÃ¬nh há»c cá»§a há»c viÃªn hiá»‡n táº¡i")
    public ResponseEntity<ApiResponse<List<RemediationPlanResponse>>> getMyPlans() {
        return ResponseEntity.ok(ApiResponse.success(remediationPlanService.getMyPlans()));
    }

    @PostMapping
    @Operation(summary = "Tạo lộ trình ôn tập TOEIC từ kết quả một bài thi đã hoàn tất")
    public ResponseEntity<ApiResponse<RemediationPlanResponse>> createPlan(
            @Valid @RequestBody CreateRemediationPlanRequest request) {
        return ResponseEntity.ok(ApiResponse.success(remediationPlanService.createPlan(request)));
    }

    @GetMapping("/{planId}")
    @Operation(summary = "Lấy tiến độ lộ trình ôn tập TOEIC của học viên hiện tại")
    public ResponseEntity<ApiResponse<RemediationPlanResponse>> getPlan(@PathVariable Long planId) {
        return ResponseEntity.ok(ApiResponse.success(remediationPlanService.getPlan(planId)));
    }

    @PostMapping("/{planId}/days/{dayNumber}/start")
    @Operation(summary = "Bắt đầu buổi học hoặc bài thi trong lộ trình")
    public ResponseEntity<ApiResponse<PlanSessionStartResponse>> startDay(
            @PathVariable Long planId, @PathVariable Integer dayNumber,
            @Valid @RequestBody StartRemediationPlanDayRequest request) {
        return ResponseEntity.ok(ApiResponse.success(remediationPlanService.startDay(planId, dayNumber, request.getDurationMinutes())));
    }
}
