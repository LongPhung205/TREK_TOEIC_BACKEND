package com.phungvanlong.trektoeic.enrollment.service;

import com.phungvanlong.trektoeic.enrollment.dto.request.ApplyVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.request.CreateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.request.UpdateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.AdminVoucherResponse;
import com.phungvanlong.trektoeic.enrollment.dto.response.VoucherApplyResponse;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service interface for promotion voucher operations and discount calculation.
 */
public interface VoucherService {

    /**
     * Preview and validate voucher discount calculation for a course class.
     *
     * @param request Request containing voucherCode and classId
     * @return Discount calculation details
     */
    VoucherApplyResponse applyVoucher(ApplyVoucherRequest request);

    /**
     * Fetch, lock, and validate voucher for checkout transaction.
     * Uses Pessimistic Write Lock (SELECT ... FOR UPDATE) to avoid overbooking voucher usage.
     *
     * @param voucherCode Voucher code
     * @param orderValue Base order fee
     * @return Locked PromotionVoucher
     */
    PromotionVoucher validateAndLockVoucher(String voucherCode, BigDecimal orderValue);

    /**
     * Compute actual discount amount for a given order value and voucher rules.
     *
     * @param voucher Promotion voucher
     * @param orderValue Base order fee
     * @return Calculated discount amount
     */
    BigDecimal calculateDiscountAmount(PromotionVoucher voucher, BigDecimal orderValue);

    /**
     * List all promotion vouchers for Admin dashboard.
     */
    List<AdminVoucherResponse> getAllVouchers();

    /**
     * Create a new promotion voucher.
     */
    AdminVoucherResponse createVoucher(CreateVoucherRequest request);

    /**
     * Toggle active/disabled status of a promotion voucher.
     */
    AdminVoucherResponse toggleVoucherStatus(Long voucherId);

    /**
     * Update an existing promotion voucher.
     */
    AdminVoucherResponse updateVoucher(Long voucherId, UpdateVoucherRequest request);

    /**
     * Soft delete a promotion voucher.
     */
    void deleteVoucher(Long voucherId);
}

