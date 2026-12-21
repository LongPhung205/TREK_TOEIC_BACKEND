package com.phungvanlong.trektoeic.payment.dto.request;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InitSepayPaymentRequest {

    @NotBlank(message = "{validation.not_blank}")
    private String enrollmentCode;

    private String paymentMethod;

    private String note;
}
