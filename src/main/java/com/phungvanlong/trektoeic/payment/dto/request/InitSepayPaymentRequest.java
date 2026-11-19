package com.phungvanlong.trektoeic.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InitSepayPaymentRequest {

    @NotBlank(message = "Mã đơn ghi danh không được để trống")
    private String enrollmentCode;

    private String paymentMethod;

    private String note;
}
