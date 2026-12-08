package com.phungvanlong.trektoeic.payment.mapper;

import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentReceiptResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.dto.response.MomoInitResponse;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.entity.PaymentMethod;
import com.phungvanlong.trektoeic.payment.entity.PaymentReceipt;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting payment entities to response DTOs.
 */
@Component
public class PaymentMapper {

    public SepayInitResponse toSepayInitResponse(PaymentTransaction transaction, CourseEnrollment enrollment,
                                                  String courseName, String className) {
        if (transaction == null || enrollment == null) return null;
        return SepayInitResponse.builder()
                .transactionCode(transaction.getTransactionCode())
                .checkoutUrl(transaction.getCheckoutUrl())
                .amount(transaction.getAmount())
                .referenceCode(transaction.getReferenceCode())
                .expiresAt(transaction.getExpiresAt())
                .enrollmentCode(enrollment.getEnrollmentCode())
                .courseName(courseName)
                .className(className)
                .studentName(enrollment.getStudentName())
                .build();
    }

    public MomoInitResponse toMomoInitResponse(PaymentTransaction transaction, CourseEnrollment enrollment,
                                                String courseName, String className) {
        if (transaction == null || enrollment == null) return null;
        return MomoInitResponse.builder()
                .transactionCode(transaction.getTransactionCode())
                .checkoutUrl(transaction.getCheckoutUrl())
                .amount(transaction.getAmount())
                .referenceCode(transaction.getReferenceCode())
                .expiresAt(transaction.getExpiresAt())
                .enrollmentCode(enrollment.getEnrollmentCode())
                .courseName(courseName)
                .className(className)
                .studentName(enrollment.getStudentName())
                .build();
    }

    public PaymentTransactionResponse toStudentTransactionResponse(PaymentTransaction t, String receiptCode) {
        if (t == null) return null;
        CourseEnrollment enrollment = t.getEnrollment();
        return PaymentTransactionResponse.builder()
                .transactionCode(t.getTransactionCode())
                .enrollmentCode(enrollment != null ? enrollment.getEnrollmentCode() : null)
                .amount(t.getAmount())
                .status(t.getStatus())
                .methodCode(t.getMethod() != null ? t.getMethod().getMethodCode() : null)
                .checkoutUrl(t.getCheckoutUrl())
                .receiptCode(receiptCode)
                .expiresAt(t.getExpiresAt())
                .paidAt(t.getPaidAt())
                .createdAt(t.getCreatedAt())
                .build();
    }

    public PaymentTransactionResponse toTransactionResponse(PaymentTransaction t, String receiptCode) {
        if (t == null) {
            return null;
        }

        CourseEnrollment enr = t.getEnrollment();
        CourseClass cc = enr != null ? enr.getCourseClass() : null;
        Course course = cc != null ? cc.getCourse() : null;
        PaymentMethod method = t.getMethod();

        String methodCode = method != null ? method.getMethodCode() : null;
        String methodName = method != null ? method.getMethodName() : null;

        String reconciledByName = null;
        if (t.getReconciledBy() != null) {
            if (t.getReconciledBy().getUserProfile() != null && t.getReconciledBy().getUserProfile().getFullName() != null) {
                reconciledByName = t.getReconciledBy().getUserProfile().getFullName();
            } else {
                reconciledByName = t.getReconciledBy().getEmail();
            }
        }

        String reconciliationType = t.getReconciliationType() != null ? t.getReconciliationType().name() : null;
        if (reconciliationType == null || "NONE".equals(reconciliationType)) {
            if ("CASH".equals(methodCode) && t.getStatus() == PaymentStatus.PENDING) {
                reconciliationType = "PENDING_MANUAL";
            }
        }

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
                .methodCode(methodCode)
                .methodName(methodName)
                .reconciliationType(reconciliationType)
                .reconciledByName(reconciledByName)
                .reconciledAt(t.getReconciledAt())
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
