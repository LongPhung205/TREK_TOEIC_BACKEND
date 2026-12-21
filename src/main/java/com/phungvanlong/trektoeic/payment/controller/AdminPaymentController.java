package com.phungvanlong.trektoeic.payment.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.enums.ReconciliationType;
import com.phungvanlong.trektoeic.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Map;

@RestController
@RequestMapping({"/admin/payments", "/api/v1/admin/payments"})
@RequiredArgsConstructor
@Tag(name = "Admin Payment Reconciliation", description = "Quản lý và đối soát giao dịch thanh toán SePay và Tiền mặt dành cho Admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final PaymentService paymentService;

    @GetMapping
    @Operation(summary = "Lấy danh sách tất cả giao dịch thanh toán (Admin đối soát)")
    public ResponseEntity<ApiResponse<PageResponse<PaymentTransactionResponse>>> getAllTransactions(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) String methodCode,
            @RequestParam(required = false) String reconciliationType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(
                Sort.Order.desc("createdAt"),
                Sort.Order.desc("id")
        ));
        PageResponse<PaymentTransactionResponse> response = paymentService.getAllTransactionsForAdmin(
                status, methodCode, reconciliationType, pageable);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách giao dịch thành công", response));
    }

    @GetMapping("/stats")
    @Operation(summary = "Lấy thống kê tổng quan doanh thu và số lượng giao dịch thanh toán")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPaymentStats() {
        Map<String, Object> stats = paymentService.getAdminPaymentStats();
        return ResponseEntity.ok(ApiResponse.success("Lấy thống kê thanh toán thành công", stats));
    }

    @PostMapping("/{transactionId}/manual-confirm")
    @Operation(summary = "Duyệt đối soát thủ công giao dịch (tiền mặt hoặc sai lệch ngân hàng)")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> manualConfirm(
            @PathVariable Long transactionId,
            @RequestParam(required = false) String note) {
        Long currentAdminId = SecurityUtils.getCurrentUserId();
        PaymentTransactionResponse response = paymentService.manualConfirmTransaction(transactionId, currentAdminId, note);
        return ResponseEntity.ok(ApiResponse.success("Duyệt đối soát giao dịch thành công", response));
    }

    @PutMapping("/{transactionId}/reconciliation")
    @Operation(summary = "Điều chỉnh trạng thái đối soát kèm lý do quản trị")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> adjustReconciliationStatus(
            @PathVariable Long transactionId,
            @RequestParam ReconciliationType reconciliationType,
            @RequestParam String note) {
        Long currentAdminId = SecurityUtils.getCurrentUserId();
        PaymentTransactionResponse response = paymentService.adjustReconciliationStatus(
                transactionId, currentAdminId, reconciliationType, note);
        return ResponseEntity.ok(ApiResponse.success("Đã cập nhật trạng thái đối soát", response));
    }

    @PostMapping("/{transactionId}/cash-not-received")
    @Operation(summary = "Cancel a cash reservation when the center did not receive payment")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> cancelCashNotReceived(
            @PathVariable Long transactionId) {
        Long currentAdminId = SecurityUtils.getCurrentUserId();
        PaymentTransactionResponse response = paymentService.cancelCashTransactionNotReceived(
                transactionId, currentAdminId);
        return ResponseEntity.ok(ApiResponse.success("Cash reservation cancelled", response));
    }

    @PostMapping("/{transactionId}/cancel-review")
    @Operation(summary = "Cancel a transaction that is pending manual review")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> cancelManualReview(
            @PathVariable Long transactionId,
            @RequestParam String reason) {
        Long currentAdminId = SecurityUtils.getCurrentUserId();
        PaymentTransactionResponse response = paymentService.cancelManualReviewTransaction(
                transactionId, currentAdminId, reason);
        return ResponseEntity.ok(ApiResponse.success("Transaction marked as cancelled", response));
    }

}
