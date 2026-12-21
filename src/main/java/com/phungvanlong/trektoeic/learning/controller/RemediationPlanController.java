package com.phungvanlong.trektoeic.learning.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest;
import com.phungvanlong.trektoeic.learning.dto.response.RemediationPlanResponse;
import com.phungvanlong.trektoeic.learning.dto.response.PlanSessionStartResponse;
import com.phungvanlong.trektoeic.learning.service.RemediationPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping({"/exam/learning-plans", "/api/v1/exam/learning-plans", "/api/exam/learning-plans"})
@RequiredArgsConstructor
@Tag(name = "Student Learning Plans")
public class RemediationPlanController {

    private final RemediationPlanService remediationPlanService;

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
            @PathVariable Long planId, @PathVariable Integer dayNumber) {
        return ResponseEntity.ok(ApiResponse.success(remediationPlanService.startDay(planId, dayNumber)));
    }
}
