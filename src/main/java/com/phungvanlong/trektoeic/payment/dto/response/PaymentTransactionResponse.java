package com.phungvanlong.trektoeic.payment.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentTransactionResponse {

    private Long id;
    private String transactionCode;
    private String enrollmentCode;
    private String studentName;
    private String studentEmail;
    private String studentPhone;
    private String courseName;
    private String className;
    private BigDecimal amount;
    private String referenceCode;
    private String gatewayTransactionId;
    private PaymentStatus status;
    private String methodCode;
    private String methodName;
    private String reconciliationType;
    private String reconciledByName;
    private LocalDateTime reconciledAt;
    private String checkoutUrl;
    private String receiptCode;
    private LocalDateTime expiresAt;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
    private String note;
}
