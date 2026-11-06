package com.phungvanlong.trektoeic.enrollment.dto.request;

import com.phungvanlong.trektoeic.enrollment.enums.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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

    @NotBlank(message = "Mã voucher không được để trống")
    @Size(max = 30, message = "Mã voucher tối đa 30 ký tự")
    private String voucherCode;

    @NotBlank(message = "Tên chiến dịch/voucher không được để trống")
    @Size(max = 150, message = "Tên voucher tối đa 150 ký tự")
    private String voucherName;

    @NotNull(message = "Loại giảm giá không được để trống")
    private DiscountType discountType;

    @NotNull(message = "Giá trị giảm giá không được để trống")
    @DecimalMin(value = "0.0", inclusive = false, message = "Giá trị giảm giá phải lớn hơn 0")
    private BigDecimal discountValue;

    @DecimalMin(value = "0.0", message = "Mức giảm tối đa không được âm")
    private BigDecimal maxDiscountAmount;

    @DecimalMin(value = "0.0", message = "Giá trị đơn tối thiểu không được âm")
    private BigDecimal minOrderValue;

    @NotNull(message = "Thời điểm bắt đầu không được để trống")
    private LocalDateTime startDate;

    @NotNull(message = "Thời điểm kết thúc không được để trống")
    private LocalDateTime endDate;

    @NotNull(message = "Giới hạn số lượt dùng không được để trống")
    @Min(value = 1, message = "Giới hạn lượt dùng tối thiểu là 1")
    private Integer usageLimit;
}

