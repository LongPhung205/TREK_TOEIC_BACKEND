package com.phungvanlong.trektoeic.payment.mapper;

import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentReceiptResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.entity.PaymentReceipt;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "transactionCode", source = "transaction.transactionCode")
    @Mapping(target = "checkoutUrl", source = "transaction.checkoutUrl")
    @Mapping(target = "amount", source = "transaction.amount")
    @Mapping(target = "referenceCode", source = "transaction.referenceCode")
    @Mapping(target = "expiresAt", source = "transaction.expiresAt")
    @Mapping(target = "enrollmentCode", source = "enrollment.enrollmentCode")
    @Mapping(target = "studentName", source = "enrollment.studentName")
    SepayInitResponse toSepayInitResponse(PaymentTransaction transaction, CourseEnrollment enrollment,
                                         String courseName, String className);

    @Mapping(target = "enrollmentCode", source = "t.enrollment.enrollmentCode")
    @Mapping(target = "methodCode", source = "t.method.methodCode")
    @Mapping(target = "studentName", ignore = true)
    @Mapping(target = "studentEmail", ignore = true)
    @Mapping(target = "studentPhone", ignore = true)
    @Mapping(target = "courseName", ignore = true)
    @Mapping(target = "className", ignore = true)
    @Mapping(target = "methodName", ignore = true)
    @Mapping(target = "reconciliationType", ignore = true)
    @Mapping(target = "reconciledByName", ignore = true)
    @Mapping(target = "reconciledAt", ignore = true)
    PaymentTransactionResponse toStudentTransactionResponse(PaymentTransaction t, String receiptCode);

    @Mapping(target = "enrollmentCode", source = "t.enrollment.enrollmentCode")
    @Mapping(target = "studentName", source = "t.enrollment.studentName")
    @Mapping(target = "studentEmail", source = "t.enrollment.studentEmail")
    @Mapping(target = "studentPhone", source = "t.enrollment.studentPhone")
    @Mapping(target = "courseName", source = "t.enrollment.courseClass.course.courseName")
    @Mapping(target = "className", source = "t.enrollment.courseClass.className")
    @Mapping(target = "methodCode", source = "t.method.methodCode")
    @Mapping(target = "methodName", source = "t.method.methodName")
    @Mapping(target = "reconciliationType", expression = "java(resolveReconciliationType(t))")
    @Mapping(target = "reconciledByName", expression = "java(resolveReconciledByName(t))")
    PaymentTransactionResponse toTransactionResponse(PaymentTransaction t, String receiptCode);

    @Mapping(target = "transactionCode", source = "transaction.transactionCode")
    @Mapping(target = "enrollmentCode", source = "transaction.enrollment.enrollmentCode")
    PaymentReceiptResponse toReceiptResponse(PaymentReceipt r);

    default String resolveReconciliationType(PaymentTransaction transaction) {
        if ((transaction.getReconciliationType() == null
                || transaction.getReconciliationType().name().equals("NONE"))
                && transaction.getMethod() != null
                && "CASH".equals(transaction.getMethod().getMethodCode())
                && transaction.getStatus() == PaymentStatus.PENDING) {
            return "PENDING_MANUAL";
        }
        return transaction.getReconciliationType() == null ? null : transaction.getReconciliationType().name();
    }

    default String resolveReconciledByName(PaymentTransaction transaction) {
        if (transaction.getReconciledBy() == null) return null;
        var account = transaction.getReconciledBy();
        return account.getUserProfile() != null && account.getUserProfile().getFullName() != null
                ? account.getUserProfile().getFullName() : account.getEmail();
    }
}
