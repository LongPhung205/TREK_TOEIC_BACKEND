package com.phungvanlong.trektoeic.enrollment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request payload for validating and applying a promotion voucher to a class fee.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApplyVoucherRequest {

    @NotBlank(message = "Mã giảm giá không được để trống")
    private String voucherCode;

    @NotNull(message = "Vui lòng chọn lớp học để áp dụng mã giảm giá")
    private Long classId;
}

