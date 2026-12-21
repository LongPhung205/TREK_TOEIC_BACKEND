package com.phungvanlong.trektoeic.enrollment.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.enrollment.dto.request.ApplyVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.request.CreateEnrollmentRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.EnrollmentResponse;
import com.phungvanlong.trektoeic.enrollment.dto.response.VoucherApplyResponse;
import com.phungvanlong.trektoeic.enrollment.service.EnrollmentService;
import com.phungvanlong.trektoeic.enrollment.service.VoucherService;
import com.phungvanlong.trektoeic.security.ratelimit.RateLimiterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * REST Controller for Course Registration and Seat Reservations (DK03 & DK04).
 */
@RestController
@RequestMapping({"/enrollments", "/api/v1/enrollments"})
@RequiredArgsConstructor
@Tag(name = "Enrollment Management", description = "Các API Đăng ký ghi danh khóa học & Giữ chỗ 24 giờ (DK03 - DK04)")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final VoucherService voucherService;
    private final RateLimiterService rateLimiterService;

    @PostMapping("/apply-voucher")
    @Operation(summary = "Kiểm tra và tính toán giảm giá voucher (DK03)")
    public ResponseEntity<ApiResponse<VoucherApplyResponse>> applyVoucher(
            @Valid @RequestBody ApplyVoucherRequest request,
            HttpServletRequest servletRequest) {
        String clientIp = rateLimiterService.resolveClientIp(servletRequest);
        if (!rateLimiterService.tryAcquire(clientIp, "apply-voucher", 15, 60)) {
            throw new AppException(ErrorCode.RATE_LIMIT_EXCEEDED);
        }
        VoucherApplyResponse response = voucherService.applyVoucher(request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("enrollment.apply_voucher_success"), response));
    }

    @PostMapping
    @Operation(summary = "Tạo đơn đăng ký giữ chỗ khóa học 24 giờ (DK03)")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> createEnrollment(
            @Valid @RequestBody CreateEnrollmentRequest request) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        EnrollmentResponse response = enrollmentService.createEnrollment(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("enrollment.create_enrollment_success"), response));
    }

    @GetMapping("/{enrollmentCode}")
    @Operation(summary = "Tra cứu chi tiết đơn đăng ký theo mã đơn (DK04)")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> getEnrollmentByCode(
            @PathVariable String enrollmentCode) {
        EnrollmentResponse response = enrollmentService.getEnrollmentByCode(enrollmentCode);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("enrollment.get_enrollment_success"), response));
    }

    @GetMapping("/my")
    @Operation(summary = "Lấy lịch sử đơn đăng ký của tài khoản hiện tại")
    public ResponseEntity<ApiResponse<PageResponse<EnrollmentResponse>>> getMyEnrollments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        PageResponse<EnrollmentResponse> response = enrollmentService.getMyEnrollments(currentUserId, pageable);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("enrollment.get_my_enrollments_success"), response));
    }

    @PatchMapping("/{enrollmentCode}/cancel")
    @Operation(summary = "Học viên hủy đơn giữ chỗ chủ động (DK04 & DK05)")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> cancelEnrollment(
            @PathVariable String enrollmentCode,
            @RequestParam(required = false, defaultValue = "Học viên tự hủy giữ chỗ") String reason) {
        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        EnrollmentResponse response = enrollmentService.cancelEnrollment(enrollmentCode, reason);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("enrollment.cancel_success"), response));
    }

    @PatchMapping("/{enrollmentCode}/confirm-payment")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Xác nhận đã thanh toán học phí (Online Gateway / Admin đối soát)")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> confirmPayment(
            @PathVariable String enrollmentCode) {
        EnrollmentResponse response = enrollmentService.confirmPayment(enrollmentCode);
        return ResponseEntity.ok(ApiResponse.success(MessageUtils.getMessage("enrollment.confirm_payment_success"), response));
    }
}

