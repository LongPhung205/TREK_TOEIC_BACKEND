package com.phungvanlong.trektoeic.enrollment.mapper;

import com.phungvanlong.trektoeic.enrollment.dto.response.EnrollmentResponse;
import com.phungvanlong.trektoeic.enrollment.dto.response.AdminVoucherResponse;
import com.phungvanlong.trektoeic.enrollment.dto.response.VoucherApplyResponse;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import com.phungvanlong.trektoeic.enrollment.enums.VoucherStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Mapper(componentModel = "spring")
public interface EnrollmentMapper {

    @Mapping(target = "courseId", source = "courseClass.course.id")
    @Mapping(target = "courseName", source = "courseClass.course.courseName")
    @Mapping(target = "classId", source = "courseClass.id")
    @Mapping(target = "classCode", source = "courseClass.classCode")
    @Mapping(target = "className", source = "courseClass.className")
    @Mapping(target = "learningFormat", source = "courseClass.learningFormat")
    @Mapping(target = "scheduleText", source = "courseClass.scheduleText")
    @Mapping(target = "roomOrLink", source = "courseClass.roomOrLink")
    @Mapping(target = "startDate", source = "courseClass.startDate")
    @Mapping(target = "voucherCode", source = "voucher.voucherCode")
    EnrollmentResponse toResponse(CourseEnrollment enrollment);

    @Mapping(target = "originalFee", source = "baseFee")
    @Mapping(target = "message", constant = "Áp dụng mã giảm giá thành công!")
    VoucherApplyResponse toVoucherApplyResponse(PromotionVoucher voucher, BigDecimal discountAmount,
                                                BigDecimal baseFee, BigDecimal finalFee);

    @Mapping(target = "remainingUsage", expression = "java(voucher.getUsageLimit() != null ? Math.max(0, voucher.getUsageLimit() - voucher.getUsedCount()) : 0)")
    @Mapping(target = "active", expression = "java(isActive(voucher, now))")
    AdminVoucherResponse toAdminVoucherResponse(PromotionVoucher voucher, LocalDateTime now);

    default boolean isActive(PromotionVoucher voucher, LocalDateTime now) {
        return voucher.getStatus() == VoucherStatus.ACTIVE
                && !now.isBefore(voucher.getStartDate())
                && !now.isAfter(voucher.getEndDate())
                && (voucher.getUsageLimit() == null || voucher.getUsedCount() < voucher.getUsageLimit());
    }
}
