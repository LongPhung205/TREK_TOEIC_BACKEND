package com.phungvanlong.trektoeic.enrollment.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.enrollment.enums.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Request payload for creating a new promotional voucher.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateVoucherRequest {

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 30, message = "{validation.size_max}")
    private String voucherCode;

    @NotBlank(message = "{validation.not_blank}")
    @Size(max = 150, message = "{validation.size_max}")
    private String voucherName;

    @NotNull(message = "{validation.not_null}")
    private DiscountType discountType;

    @NotNull(message = "{validation.not_null}")
    @DecimalMin(value = "0.0", inclusive = false, message = "{validation.decimal_min}")
    private BigDecimal discountValue;

    @DecimalMin(value = "0.0", message = "{validation.decimal_min}")
    private BigDecimal maxDiscountAmount;

    @DecimalMin(value = "0.0", message = "{validation.decimal_min}")
    private BigDecimal minOrderValue;

    @NotNull(message = "{validation.not_null}")
    private LocalDateTime startDate;

    @NotNull(message = "{validation.not_null}")
    private LocalDateTime endDate;

    @NotNull(message = "{validation.not_null}")
    @Min(value = 1, message = "{validation.min_value}")
    private Integer usageLimit;
}

