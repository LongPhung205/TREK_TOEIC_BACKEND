package com.phungvanlong.trektoeic.enrollment.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.enrollment.dto.request.CreateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.request.UpdateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.AdminVoucherResponse;
import com.phungvanlong.trektoeic.enrollment.service.VoucherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

/**
 * REST Controller for Admin Promotional Voucher operations.
 */
@RestController
@RequestMapping({"/api/v1/admin/vouchers", "/admin/vouchers"})
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Voucher Management", description = "Các API Quản lý & Tạo mã giảm giá dành cho Admin")
public class AdminVoucherController {

    private final VoucherService voucherService;

    @GetMapping
    @Operation(summary = "Lấy danh sách toàn bộ mã giảm giá và chiến dịch khuyến mãi")
    public ResponseEntity<ApiResponse<List<AdminVoucherResponse>>> getAllVouchers() {
        List<AdminVoucherResponse> response = voucherService.getAllVouchers();
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("voucher.get_all_success"), response));
    }

    @PostMapping
    @Operation(summary = "Tạo mã giảm giá khuyến mãi mới")
    public ResponseEntity<ApiResponse<AdminVoucherResponse>> createVoucher(
            @Valid @RequestBody CreateVoucherRequest request) {
        AdminVoucherResponse response = voucherService.createVoucher(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(MessageUtils.getMessage("voucher.create_success"), response));
    }

    @PatchMapping("/{voucherId}/toggle-status")
    @Operation(summary = "Bật/Tắt kích hoạt mã giảm giá")
    public ResponseEntity<ApiResponse<AdminVoucherResponse>> toggleVoucherStatus(
            @PathVariable Long voucherId) {
        AdminVoucherResponse response = voucherService.toggleVoucherStatus(voucherId);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("voucher.toggle_status_success"), response));
    }

    @PutMapping("/{voucherId}")
    @Operation(summary = "Cập nhật thông tin mã giảm giá")
    public ResponseEntity<ApiResponse<AdminVoucherResponse>> updateVoucher(
            @PathVariable Long voucherId,
            @Valid @RequestBody UpdateVoucherRequest request) {
        AdminVoucherResponse response = voucherService.updateVoucher(voucherId, request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("voucher.update_success"), response));
    }

    @DeleteMapping("/{voucherId}")
    @Operation(summary = "Xóa mềm mã giảm giá")
    public ResponseEntity<ApiResponse<Void>> deleteVoucher(@PathVariable Long voucherId) {
        voucherService.deleteVoucher(voucherId);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("voucher.delete_success"), null));
    }
}

