package com.phungvanlong.trektoeic.payment.controller;

import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/admin/payments", "/api/v1/admin/payments"})
@RequiredArgsConstructor
@Tag(name = "Admin Payment Reconciliation", description = "Quản lý và đối soát giao dịch thanh toán SePay dành cho Admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final PaymentService paymentService;

    @GetMapping
    @Operation(summary = "Lấy danh sách tất cả giao dịch thanh toán (Admin đối soát)")
    public ResponseEntity<ApiResponse<PageResponse<PaymentTransactionResponse>>> getAllTransactions(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        Pageable pageable = PageRequest.of(page, size);
        PageResponse<PaymentTransactionResponse> response = paymentService.getAllTransactionsForAdmin(status, pageable);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách giao dịch thành công", response));
    }

    @GetMapping("/stats")
    @Operation(summary = "Lấy thống kê tổng quan doanh thu và số lượng giao dịch thanh toán")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPaymentStats() {
        Map<String, Object> stats = paymentService.getAdminPaymentStats();
        return ResponseEntity.ok(ApiResponse.success("Lấy thống kê thanh toán thành công", stats));
    }

    @PostMapping("/{transactionId}/manual-confirm")
    @Operation(summary = "Duyệt đối soát thủ công giao dịch (khi học viên chuyển thiếu tiền hoặc sai cú pháp)")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> manualConfirm(
            @PathVariable Long transactionId,
            @RequestParam(required = false) String note) {
        PaymentTransactionResponse response = paymentService.manualConfirmTransaction(transactionId, note);
        return ResponseEntity.ok(ApiResponse.success("Duyệt đối soát giao dịch thành công", response));
    }
}
