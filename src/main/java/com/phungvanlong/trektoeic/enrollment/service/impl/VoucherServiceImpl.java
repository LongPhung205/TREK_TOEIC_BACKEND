package com.phungvanlong.trektoeic.enrollment.service.impl;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.dto.request.ApplyVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.request.CreateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.request.UpdateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.AdminVoucherResponse;
import com.phungvanlong.trektoeic.enrollment.dto.response.VoucherApplyResponse;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import com.phungvanlong.trektoeic.enrollment.enums.DiscountType;
import com.phungvanlong.trektoeic.enrollment.enums.VoucherStatus;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import com.phungvanlong.trektoeic.enrollment.service.VoucherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service implementation for validating promotion vouchers and calculating fee discounts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherServiceImpl implements VoucherService {

    private final PromotionVoucherRepository promotionVoucherRepository;
    private final CourseClassRepository courseClassRepository;

    @Override
    @Transactional(readOnly = true)
    public VoucherApplyResponse applyVoucher(ApplyVoucherRequest request) {
        CourseClass courseClass = courseClassRepository.findByIdAndIsDeletedFalse(request.getClassId())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        Course course = courseClass.getCourse();
        BigDecimal baseFee = course.getDiscountedFee() != null ? course.getDiscountedFee() : course.getOriginalFee();

        String code = request.getVoucherCode().trim().toUpperCase();
        PromotionVoucher voucher = promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse(code)
                .orElseThrow(() -> new AppException(ErrorCode.VOUCHER_NOT_FOUND));

        validateVoucherRules(voucher, baseFee);

        BigDecimal discountAmount = calculateDiscountAmount(voucher, baseFee);
        BigDecimal finalFee = baseFee.subtract(discountAmount);
        if (finalFee.compareTo(BigDecimal.ZERO) < 0) {
            finalFee = BigDecimal.ZERO;
        }

        return VoucherApplyResponse.builder()
                .voucherCode(voucher.getVoucherCode())
                .voucherName(voucher.getVoucherName())
                .discountType(voucher.getDiscountType())
                .discountValue(voucher.getDiscountValue())
                .discountAmount(discountAmount)
                .originalFee(baseFee)
                .finalFee(finalFee)
                .message("Áp dụng mã giảm giá thành công!")
                .build();
    }

    @Override
    @Transactional
    public PromotionVoucher validateAndLockVoucher(String voucherCode, BigDecimal orderValue) {
        String code = voucherCode.trim().toUpperCase();
        PromotionVoucher voucher = promotionVoucherRepository.findByVoucherCodeWithLock(code)
                .orElseThrow(() -> new AppException(ErrorCode.VOUCHER_NOT_FOUND));

        validateVoucherRules(voucher, orderValue);
        return voucher;
    }

    @Override
    public BigDecimal calculateDiscountAmount(PromotionVoucher voucher, BigDecimal orderValue) {
        BigDecimal discountAmount;
        if (voucher.getDiscountType() == DiscountType.PERCENT) {
            discountAmount = orderValue.multiply(voucher.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (voucher.getMaxDiscountAmount() != null && discountAmount.compareTo(voucher.getMaxDiscountAmount()) > 0) {
                discountAmount = voucher.getMaxDiscountAmount();
            }
        } else {
            discountAmount = voucher.getDiscountValue();
            if (discountAmount.compareTo(orderValue) > 0) {
                discountAmount = orderValue;
            }
        }
        return discountAmount;
    }

    private void validateVoucherRules(PromotionVoucher voucher, BigDecimal orderValue) {
        if (voucher.getStatus() != VoucherStatus.ACTIVE) {
            throw new AppException(ErrorCode.VOUCHER_INACTIVE);
        }

        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(voucher.getStartDate())) {
            throw new AppException(ErrorCode.VOUCHER_NOT_STARTED);
        }

        if (now.isAfter(voucher.getEndDate())) {
            throw new AppException(ErrorCode.VOUCHER_EXPIRED);
        }

        if (voucher.getUsageLimit() != null && voucher.getUsedCount() >= voucher.getUsageLimit()) {
            throw new AppException(ErrorCode.VOUCHER_LIMIT_EXCEEDED);
        }

        if (voucher.getMinOrderValue() != null && orderValue.compareTo(voucher.getMinOrderValue()) < 0) {
            throw new AppException(ErrorCode.VOUCHER_MIN_ORDER_NOT_MET);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminVoucherResponse> getAllVouchers() {
        List<PromotionVoucher> vouchers = promotionVoucherRepository.findAllByIsDeletedFalseOrderByCreatedAtDesc();
        return vouchers.stream().map(this::toAdminVoucherResponse).toList();
    }

    @Override
    @Transactional
    public AdminVoucherResponse createVoucher(CreateVoucherRequest request) {
        String code = request.getVoucherCode().trim().toUpperCase();
        if (promotionVoucherRepository.existsByVoucherCodeAndIsDeletedFalse(code)) {
            throw new AppException(ErrorCode.VOUCHER_CODE_EXISTED);
        }

        PromotionVoucher voucher = PromotionVoucher.builder()
                .voucherCode(code)
                .voucherName(request.getVoucherName().trim())
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .maxDiscountAmount(request.getMaxDiscountAmount())
                .minOrderValue(request.getMinOrderValue())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .usageLimit(request.getUsageLimit())
                .usedCount(0)
                .status(VoucherStatus.ACTIVE)
                .build();

        PromotionVoucher saved = promotionVoucherRepository.save(voucher);
        log.info("Created new promotional voucher: {} - {}", saved.getVoucherCode(), saved.getVoucherName());
        return toAdminVoucherResponse(saved);
    }

    @Override
    @Transactional
    public AdminVoucherResponse toggleVoucherStatus(Long voucherId) {
        PromotionVoucher voucher = promotionVoucherRepository.findByIdAndIsDeletedFalse(voucherId)
                .orElseThrow(() -> new AppException(ErrorCode.VOUCHER_NOT_FOUND));

        if (voucher.getStatus() == VoucherStatus.ACTIVE) {
            voucher.setStatus(VoucherStatus.DISABLED);
        } else {
            voucher.setStatus(VoucherStatus.ACTIVE);
        }

        PromotionVoucher updated = promotionVoucherRepository.save(voucher);
        log.info("Toggled voucher {} status to {}", updated.getVoucherCode(), updated.getStatus());
        return toAdminVoucherResponse(updated);
    }

    @Override
    @Transactional
    public AdminVoucherResponse updateVoucher(Long voucherId, UpdateVoucherRequest request) {
        PromotionVoucher voucher = promotionVoucherRepository.findByIdAndIsDeletedFalse(voucherId)
                .orElseThrow(() -> new AppException(ErrorCode.VOUCHER_NOT_FOUND));

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new AppException(ErrorCode.VOUCHER_DATE_INVALID);
        }

        if (request.getUsageLimit() < voucher.getUsedCount()) {
            throw new AppException(ErrorCode.VOUCHER_USAGE_LIMIT_INVALID);
        }

        voucher.setVoucherName(request.getVoucherName());
        voucher.setDiscountType(request.getDiscountType());
        voucher.setDiscountValue(request.getDiscountValue());
        voucher.setMaxDiscountAmount(request.getMaxDiscountAmount());
        voucher.setMinOrderValue(request.getMinOrderValue());
        voucher.setStartDate(request.getStartDate());
        voucher.setEndDate(request.getEndDate());
        voucher.setUsageLimit(request.getUsageLimit());

        PromotionVoucher updated = promotionVoucherRepository.save(voucher);
        log.info("Updated promotional voucher: {} - {}", updated.getVoucherCode(), updated.getVoucherName());
        return toAdminVoucherResponse(updated);
    }

    @Override
    @Transactional
    public void deleteVoucher(Long voucherId) {
        PromotionVoucher voucher = promotionVoucherRepository.findByIdAndIsDeletedFalse(voucherId)
                .orElseThrow(() -> new AppException(ErrorCode.VOUCHER_NOT_FOUND));

        voucher.setDeleted(true);
        voucher.setStatus(VoucherStatus.DISABLED);
        promotionVoucherRepository.save(voucher);
        log.info("Soft deleted promotional voucher id: {}, code: {}", voucherId, voucher.getVoucherCode());
    }

    private AdminVoucherResponse toAdminVoucherResponse(PromotionVoucher v) {
        LocalDateTime now = LocalDateTime.now();
        boolean isActive = v.getStatus() == VoucherStatus.ACTIVE
                && !now.isBefore(v.getStartDate())
                && !now.isAfter(v.getEndDate())
                && (v.getUsageLimit() == null || v.getUsedCount() < v.getUsageLimit());

        int remaining = v.getUsageLimit() != null ? Math.max(0, v.getUsageLimit() - v.getUsedCount()) : 0;

        return AdminVoucherResponse.builder()
                .id(v.getId())
                .voucherCode(v.getVoucherCode())
                .voucherName(v.getVoucherName())
                .discountType(v.getDiscountType())
                .discountValue(v.getDiscountValue())
                .maxDiscountAmount(v.getMaxDiscountAmount())
                .minOrderValue(v.getMinOrderValue())
                .startDate(v.getStartDate())
                .endDate(v.getEndDate())
                .usageLimit(v.getUsageLimit())
                .usedCount(v.getUsedCount())
                .remainingUsage(remaining)
                .status(v.getStatus())
                .active(isActive)
                .build();
    }
}

