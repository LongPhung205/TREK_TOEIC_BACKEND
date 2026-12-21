package com.phungvanlong.trektoeic.payment.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SepayInitResponse {

    private String transactionCode;
    private String checkoutUrl;
    private BigDecimal amount;
    private String referenceCode;
    private LocalDateTime expiresAt;
    private String enrollmentCode;
    private String courseName;
    private String className;
    private String studentName;
}
