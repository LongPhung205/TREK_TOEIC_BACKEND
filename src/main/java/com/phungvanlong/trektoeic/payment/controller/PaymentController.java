package com.phungvanlong.trektoeic.payment.controller;

import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.payment.dto.request.InitSepayPaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentReceiptResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.dto.response.MomoInitResponse;
import com.phungvanlong.trektoeic.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping({"/payment", "/api/v1/payment"})
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payment Management", description = "Các API thanh toán học phí qua SePay Sandbox")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/sepay/init")
    @Operation(summary = "Khởi tạo giao dịch thanh toán qua cổng SePay Sandbox")
    public ResponseEntity<ApiResponse<SepayInitResponse>> initPayment(
            @Valid @RequestBody InitSepayPaymentRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        SepayInitResponse response = paymentService.initSepayCheckout(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("Khởi tạo thanh toán SePay thành công", response));
    }

    @PostMapping("/momo/init")
    @Operation(summary = "Khởi tạo giao dịch MoMo Sandbox")
    public ResponseEntity<ApiResponse<MomoInitResponse>> initMomoPayment(
            @Valid @RequestBody InitSepayPaymentRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        MomoInitResponse response = paymentService.initMomoCheckout(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("Khởi tạo thanh toán MoMo thành công", response));
    }

    @PostMapping("/payos/init")
    @Operation(summary = "Khởi tạo thanh toán PayOS")
    public ResponseEntity<ApiResponse<SepayInitResponse>> initPayosPayment(
            @Valid @RequestBody InitSepayPaymentRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        SepayInitResponse response = paymentService.initPayosCheckout(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("Khởi tạo thanh toán PayOS thành công", response));
    }

    @PostMapping("/cash/init")
    @Operation(summary = "Khởi tạo giao dịch thanh toán tiền mặt tại quầy trung tâm")
    public ResponseEntity<ApiResponse<SepayInitResponse>> initCashPayment(
            @Valid @RequestBody InitSepayPaymentRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        SepayInitResponse response = paymentService.initCashCheckout(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success("Khởi tạo thanh toán tiền mặt thành công", response));
    }

    @GetMapping("/transactions/{transactionCode}/status")
    @Operation(summary = "Kiểm tra trạng thái giao dịch thanh toán theo mã transaction")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> getTransactionStatus(
            @PathVariable String transactionCode) {
        PaymentTransactionResponse response = paymentService.getTransactionByCode(transactionCode);
        return ResponseEntity.ok(ApiResponse.success("Lấy trạng thái giao dịch thành công", response));
    }

    @GetMapping("/enrollments/{enrollmentCode}/status")
    @Operation(summary = "Kiểm tra trạng thái thanh toán mới nhất theo mã đơn ghi danh")
    public ResponseEntity<ApiResponse<PaymentTransactionResponse>> getEnrollmentPaymentStatus(
            @PathVariable String enrollmentCode) {
        PaymentTransactionResponse response = paymentService.getTransactionByEnrollmentCode(enrollmentCode);
        return ResponseEntity.ok(ApiResponse.success("Lấy trạng thái thanh toán thành công", response));
    }

    @GetMapping("/receipts/{transactionCode}")
    @Operation(summary = "Lấy biên lai thu học phí điện tử theo mã giao dịch")
    public ResponseEntity<ApiResponse<PaymentReceiptResponse>> getReceipt(
            @PathVariable String transactionCode) {
        PaymentReceiptResponse response = paymentService.getReceiptByTransactionCode(transactionCode);
        return ResponseEntity.ok(ApiResponse.success("Lấy biên lai điện tử thành công", response));
    }

    @GetMapping("/history")
    @Operation(summary = "Lấy lịch sử thanh toán học phí của học viên")
    public ResponseEntity<ApiResponse<PageResponse<PaymentTransactionResponse>>> getMyPaymentHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        Pageable pageable = PageRequest.of(page, size);
        PageResponse<PaymentTransactionResponse> response = paymentService.getMyPaymentHistory(currentUserId, pageable);
        return ResponseEntity.ok(ApiResponse.success("Lấy lịch sử thanh toán thành công", response));
    }

}
