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
public class PaymentReceiptResponse {

    private String receiptCode;
    private String transactionCode;
    private String enrollmentCode;
    private String studentName;
    private String courseName;
    private String className;
    private BigDecimal amountPaid;
    private String pdfUrl;
    private LocalDateTime issuedAt;
}
