package com.phungvanlong.trektoeic.enrollment.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.enrollment.enums.DiscountType;

import java.math.BigDecimal;

/**
 * Result response after successfully applying a promotion voucher.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VoucherApplyResponse {

    private String voucherCode;
    private String voucherName;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal discountAmount;
    private BigDecimal originalFee;
    private BigDecimal finalFee;
    private String message;
}

