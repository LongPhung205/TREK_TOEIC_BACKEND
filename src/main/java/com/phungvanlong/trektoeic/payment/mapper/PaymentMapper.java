package com.phungvanlong.trektoeic.payment.mapper;

import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentReceiptResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.entity.PaymentReceipt;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting payment entities to response DTOs.
 */
@Component
public class PaymentMapper {

    public PaymentTransactionResponse toTransactionResponse(PaymentTransaction t, String receiptCode) {
        if (t == null) {
            return null;
        }

        CourseEnrollment enr = t.getEnrollment();
        CourseClass cc = enr != null ? enr.getCourseClass() : null;
        Course course = cc != null ? cc.getCourse() : null;

        return PaymentTransactionResponse.builder()
                .id(t.getId())
                .transactionCode(t.getTransactionCode())
                .enrollmentCode(enr != null ? enr.getEnrollmentCode() : null)
                .studentName(enr != null ? enr.getStudentName() : null)
                .studentEmail(enr != null ? enr.getStudentEmail() : null)
                .studentPhone(enr != null ? enr.getStudentPhone() : null)
                .courseName(course != null ? course.getCourseName() : null)
                .className(cc != null ? cc.getClassName() : null)
                .amount(t.getAmount())
                .referenceCode(t.getReferenceCode())
                .gatewayTransactionId(t.getGatewayTransactionId())
                .status(t.getStatus())
                .checkoutUrl(t.getCheckoutUrl())
                .receiptCode(receiptCode)
                .expiresAt(t.getExpiresAt())
                .paidAt(t.getPaidAt())
                .createdAt(t.getCreatedAt())
                .note(t.getNote())
                .build();
    }

    public PaymentReceiptResponse toReceiptResponse(PaymentReceipt r) {
        if (r == null) {
            return null;
        }

        PaymentTransaction t = r.getTransaction();
        CourseEnrollment enr = t != null ? t.getEnrollment() : null;

        return PaymentReceiptResponse.builder()
                .receiptCode(r.getReceiptCode())
                .transactionCode(t != null ? t.getTransactionCode() : null)
                .enrollmentCode(enr != null ? enr.getEnrollmentCode() : null)
                .studentName(r.getStudentName())
                .courseName(r.getCourseName())
                .className(r.getClassName())
                .amountPaid(r.getAmountPaid())
                .pdfUrl(r.getPdfUrl())
                .issuedAt(r.getIssuedAt())
                .build();
    }
}
