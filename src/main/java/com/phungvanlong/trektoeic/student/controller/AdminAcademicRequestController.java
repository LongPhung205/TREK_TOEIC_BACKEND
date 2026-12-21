package com.phungvanlong.trektoeic.student.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.student.dto.request.ApproveTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateClassTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.CreateSuspensionRequest;
import com.phungvanlong.trektoeic.student.dto.request.RejectTransferRequest;
import com.phungvanlong.trektoeic.student.dto.request.ResumeStudyRequest;
import com.phungvanlong.trektoeic.student.dto.response.ClassTransferResponse;
import com.phungvanlong.trektoeic.student.dto.response.StudentSuspensionResponse;
import com.phungvanlong.trektoeic.student.dto.response.SuggestedClassForResumeDto;
import com.phungvanlong.trektoeic.student.enums.SuspensionStatus;
import com.phungvanlong.trektoeic.student.enums.TransferStatus;
import com.phungvanlong.trektoeic.student.service.AcademicRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/admin/academic-requests", "/admin/academic-requests"})
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC')")
@Tag(name = "Admin Academic Requests", description = "Các API Xử lý Yêu cầu Học vụ: Chuyển lớp, Bảo lưu & Kích hoạt học lại (LH01 Tab 2 / LH05)")
public class AdminAcademicRequestController {

    private final AcademicRequestService academicRequestService;

    @GetMapping("/transfers")
    @Operation(summary = "Lấy danh sách yêu cầu chuyển lớp (có thể lọc theo trạng thái)")
    public ResponseEntity<ApiResponse<List<ClassTransferResponse>>> getAllTransfers(
            @RequestParam(required = false) TransferStatus status
    ) {
        List<ClassTransferResponse> transfers = academicRequestService.getAllTransfers(status);
        return ResponseEntity.ok(ApiResponse.success(transfers));
    }

    @PostMapping("/transfers")
    @Operation(summary = "Tạo mới yêu cầu chuyển lớp")
    public ResponseEntity<ApiResponse<ClassTransferResponse>> createTransfer(
            @Valid @RequestBody CreateClassTransferRequest request
    ) {
        ClassTransferResponse response = academicRequestService.createTransfer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Yêu cầu chuyển lớp đã được tạo thành công", response));
    }

    @PostMapping("/transfers/{id}/approve")
    @Operation(summary = "Phê duyệt yêu cầu chuyển lớp & tự động cân bằng sĩ số hai lớp")
    public ResponseEntity<ApiResponse<ClassTransferResponse>> approveTransfer(
            @PathVariable Long id,
            @RequestBody(required = false) ApproveTransferRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        ClassTransferResponse response = academicRequestService.approveTransfer(id, request, adminId);
        return ResponseEntity.ok(ApiResponse.success("Phê duyệt chuyển lớp thành công", response));
    }

    @PostMapping("/transfers/{id}/reject")
    @Operation(summary = "Từ chối yêu cầu chuyển lớp")
    public ResponseEntity<ApiResponse<ClassTransferResponse>> rejectTransfer(
            @PathVariable Long id,
            @RequestBody(required = false) RejectTransferRequest request
    ) {
        Long adminId = SecurityUtils.getCurrentUserId();
        String note = request != null ? request.getRejectionNote() : null;
        ClassTransferResponse response = academicRequestService.rejectTransfer(id, note, adminId);
        return ResponseEntity.ok(ApiResponse.success("Từ chối chuyển lớp thành công", response));
    }

    @GetMapping("/suspensions")
    @Operation(summary = "Lấy danh sách hồ sơ bảo lưu (có thể lọc theo trạng thái)")
    public ResponseEntity<ApiResponse<List<StudentSuspensionResponse>>> getAllSuspensions(
            @RequestParam(required = false) SuspensionStatus status
    ) {
        List<StudentSuspensionResponse> suspensions = academicRequestService.getAllSuspensions(status);
        return ResponseEntity.ok(ApiResponse.success(suspensions));
    }

    @PostMapping("/suspensions")
    @Operation(summary = "Tạo hồ sơ bảo lưu, tự động lưu số buổi đã học & nhả slot sĩ số")
    public ResponseEntity<ApiResponse<StudentSuspensionResponse>> createSuspension(
            @Valid @RequestBody CreateSuspensionRequest request
    ) {
        StudentSuspensionResponse response = academicRequestService.createSuspension(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Hồ sơ bảo lưu đã được tạo thành công", response));
    }

    @GetMapping("/suspensions/{id}/suggested-classes")
    @Operation(summary = "Gợi ý các lớp học có tiến độ tương đồng nhất để kích hoạt học lại")
    public ResponseEntity<ApiResponse<List<SuggestedClassForResumeDto>>> getSuggestedClassesForResume(
            @PathVariable Long id
    ) {
        List<SuggestedClassForResumeDto> suggestions = academicRequestService.getSuggestedClassesForResume(id);
        return ResponseEntity.ok(ApiResponse.success(suggestions));
    }

    @PostMapping("/suspensions/{id}/resume")
    @Operation(summary = "Kích hoạt học lại cho học viên vào lớp mục tiêu & cộng sĩ số")
    public ResponseEntity<ApiResponse<StudentSuspensionResponse>> resumeStudy(
            @PathVariable Long id,
            @Valid @RequestBody ResumeStudyRequest request
    ) {
        StudentSuspensionResponse response = academicRequestService.resumeStudy(id, request);
        return ResponseEntity.ok(ApiResponse.success("Kích hoạt học lại thành công", response));
    }
}
