package com.phungvanlong.trektoeic.enrollment.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.enrollment.enums.DiscountType;
import com.phungvanlong.trektoeic.enrollment.enums.VoucherStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Detailed voucher response for Admin management panel.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminVoucherResponse {

    private Long id;
    private String voucherCode;
    private String voucherName;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal maxDiscountAmount;
    private BigDecimal minOrderValue;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer usageLimit;
    private Integer usedCount;
    private Integer remainingUsage;
    private VoucherStatus status;
    private boolean active;
}

