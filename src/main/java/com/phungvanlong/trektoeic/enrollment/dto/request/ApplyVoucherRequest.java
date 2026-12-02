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

    @NotBlank(message = "{validation.not_blank}")
    private String voucherCode;

    @NotNull(message = "{validation.not_null}")
    private Long classId;
}

