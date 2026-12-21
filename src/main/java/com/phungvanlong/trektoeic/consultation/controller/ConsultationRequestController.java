package com.phungvanlong.trektoeic.consultation.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.consultation.dto.CreateConsultationRequest;
import com.phungvanlong.trektoeic.consultation.dto.UpdateConsultationRequest;
import com.phungvanlong.trektoeic.consultation.entity.ConsultationRequest;
import com.phungvanlong.trektoeic.consultation.service.ConsultationRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ConsultationRequestController {
    private final ConsultationRequestService service;

    @PostMapping({"/api/v1/consultation-requests", "/consultation-requests"})
    public ResponseEntity<ApiResponse<ConsultationRequest>> create(
        @Valid @RequestBody CreateConsultationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(service.create(request)));
    }

    @GetMapping({"/api/v1/admin/consultation-requests", "/admin/consultation-requests"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<ConsultationRequest>>> list() {
        return ResponseEntity.ok(ApiResponse.success(service.findAll()));
    }

    @PatchMapping({"/api/v1/admin/consultation-requests/{id}", "/admin/consultation-requests/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<ConsultationRequest>> update(
        @PathVariable Long id,
        @Valid @RequestBody UpdateConsultationRequest request) {
        return ResponseEntity.ok(ApiResponse.success(service.update(id, request)));
    }
}
