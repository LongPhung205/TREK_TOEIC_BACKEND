package com.phungvanlong.trektoeic.enrollment.service;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.dto.request.ApplyVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.request.UpdateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.AdminVoucherResponse;
import com.phungvanlong.trektoeic.enrollment.dto.response.VoucherApplyResponse;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import com.phungvanlong.trektoeic.enrollment.mapper.EnrollmentMapper;
import com.phungvanlong.trektoeic.enrollment.enums.DiscountType;
import com.phungvanlong.trektoeic.enrollment.enums.VoucherStatus;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import com.phungvanlong.trektoeic.enrollment.service.impl.VoucherServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VoucherServiceTest {

    @Mock
    private PromotionVoucherRepository promotionVoucherRepository;

    @Mock
    private CourseClassRepository courseClassRepository;

    @Spy
    private EnrollmentMapper enrollmentMapper = org.mapstruct.factory.Mappers.getMapper(EnrollmentMapper.class);

    @InjectMocks
    private VoucherServiceImpl voucherService;

    private CourseClass testClass;
    private PromotionVoucher percentVoucher;
    private PromotionVoucher fixedVoucher;

    @BeforeEach
    void setUp() {
        Course testCourse = Course.builder()
                .id(1L)
                .courseName("Khóa TOEIC 650+")
                .originalFee(new BigDecimal("4000000.00"))
                .discountedFee(new BigDecimal("3500000.00"))
                .build();

        testClass = CourseClass.builder()
                .id(10L)
                .course(testCourse)
                .build();

        percentVoucher = PromotionVoucher.builder()
                .id(100L)
                .voucherCode("TREK10")
                .voucherName("Giảm 10% học phí")
                .discountType(DiscountType.PERCENT)
                .discountValue(new BigDecimal("10.00"))
                .maxDiscountAmount(new BigDecimal("500000.00"))
                .minOrderValue(new BigDecimal("2000000.00"))
                .startDate(LocalDateTime.now().minusDays(5))
                .endDate(LocalDateTime.now().plusDays(10))
                .usageLimit(100)
                .usedCount(10)
                .status(VoucherStatus.ACTIVE)
                .build();

        fixedVoucher = PromotionVoucher.builder()
                .id(101L)
                .voucherCode("DISCOUNT200")
                .voucherName("Giảm ngay 200k")
                .discountType(DiscountType.FIXED_AMOUNT)
                .discountValue(new BigDecimal("200000.00"))
                .minOrderValue(new BigDecimal("1000000.00"))
                .startDate(LocalDateTime.now().minusDays(5))
                .endDate(LocalDateTime.now().plusDays(10))
                .usageLimit(50)
                .usedCount(5)
                .status(VoucherStatus.ACTIVE)
                .build();
    }

    @Test
    void testApplyVoucher_PercentDiscount_Success() {
        when(courseClassRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testClass));
        when(promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse("TREK10")).thenReturn(Optional.of(percentVoucher));

        ApplyVoucherRequest request = ApplyVoucherRequest.builder()
                .classId(10L)
                .voucherCode("TREK10")
                .build();

        VoucherApplyResponse response = voucherService.applyVoucher(request);

        assertNotNull(response);
        assertEquals("TREK10", response.getVoucherCode());
        // 3,500,000 * 10% = 350,000
        assertEquals(new BigDecimal("350000.00"), response.getDiscountAmount());
        assertEquals(new BigDecimal("3150000.00"), response.getFinalFee());
    }

    @Test
    void testApplyVoucher_PercentDiscount_CappedAtMax() {
        // Set discount percentage to 20% -> 3,500,000 * 20% = 700,000 > max 500,000
        percentVoucher.setDiscountValue(new BigDecimal("20.00"));
        when(courseClassRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testClass));
        when(promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse("TREK10")).thenReturn(Optional.of(percentVoucher));

        ApplyVoucherRequest request = ApplyVoucherRequest.builder()
                .classId(10L)
                .voucherCode("TREK10")
                .build();

        VoucherApplyResponse response = voucherService.applyVoucher(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("500000.00"), response.getDiscountAmount());
        assertEquals(new BigDecimal("3000000.00"), response.getFinalFee());
    }

    @Test
    void testApplyVoucher_FixedAmount_Success() {
        when(courseClassRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testClass));
        when(promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse("DISCOUNT200")).thenReturn(Optional.of(fixedVoucher));

        ApplyVoucherRequest request = ApplyVoucherRequest.builder()
                .classId(10L)
                .voucherCode("DISCOUNT200")
                .build();

        VoucherApplyResponse response = voucherService.applyVoucher(request);

        assertNotNull(response);
        assertEquals(new BigDecimal("200000.00"), response.getDiscountAmount());
        assertEquals(new BigDecimal("3300000.00"), response.getFinalFee());
    }

    @Test
    void testApplyVoucher_VoucherNotFound_ThrowsException() {
        when(courseClassRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testClass));
        when(promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse("INVALID")).thenReturn(Optional.empty());

        ApplyVoucherRequest request = ApplyVoucherRequest.builder()
                .classId(10L)
                .voucherCode("INVALID")
                .build();

        AppException ex = assertThrows(AppException.class, () -> voucherService.applyVoucher(request));
        assertEquals(ErrorCode.VOUCHER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void testApplyVoucher_VoucherExpired_ThrowsException() {
        percentVoucher.setEndDate(LocalDateTime.now().minusDays(1));
        when(courseClassRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testClass));
        when(promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse("TREK10")).thenReturn(Optional.of(percentVoucher));

        ApplyVoucherRequest request = ApplyVoucherRequest.builder()
                .classId(10L)
                .voucherCode("TREK10")
                .build();

        AppException ex = assertThrows(AppException.class, () -> voucherService.applyVoucher(request));
        assertEquals(ErrorCode.VOUCHER_EXPIRED, ex.getErrorCode());
    }

    @Test
    void testApplyVoucher_UsageLimitExceeded_ThrowsException() {
        percentVoucher.setUsedCount(100);
        percentVoucher.setUsageLimit(100);
        when(courseClassRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testClass));
        when(promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse("TREK10")).thenReturn(Optional.of(percentVoucher));

        ApplyVoucherRequest request = ApplyVoucherRequest.builder()
                .classId(10L)
                .voucherCode("TREK10")
                .build();

        AppException ex = assertThrows(AppException.class, () -> voucherService.applyVoucher(request));
        assertEquals(ErrorCode.VOUCHER_LIMIT_EXCEEDED, ex.getErrorCode());
    }

    @Test
    void testApplyVoucher_MinOrderNotMet_ThrowsException() {
        percentVoucher.setMinOrderValue(new BigDecimal("5000000.00")); // Base fee is 3,500,000 < 5,000,000
        when(courseClassRepository.findByIdAndIsDeletedFalse(10L)).thenReturn(Optional.of(testClass));
        when(promotionVoucherRepository.findByVoucherCodeAndIsDeletedFalse("TREK10")).thenReturn(Optional.of(percentVoucher));

        ApplyVoucherRequest request = ApplyVoucherRequest.builder()
                .classId(10L)
                .voucherCode("TREK10")
                .build();

        AppException ex = assertThrows(AppException.class, () -> voucherService.applyVoucher(request));
        assertEquals(ErrorCode.VOUCHER_MIN_ORDER_NOT_MET, ex.getErrorCode());
    }

    @Test
    void testUpdateVoucher_Success() {
        when(promotionVoucherRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(percentVoucher));
        when(promotionVoucherRepository.save(any(PromotionVoucher.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateVoucherRequest updateRequest = UpdateVoucherRequest.builder()
                .voucherName("Giảm 15% học phí siêu ưu đãi")
                .discountType(DiscountType.PERCENT)
                .discountValue(new BigDecimal("15.00"))
                .maxDiscountAmount(new BigDecimal("600000.00"))
                .minOrderValue(new BigDecimal("2000000.00"))
                .startDate(LocalDateTime.now().minusDays(1))
                .endDate(LocalDateTime.now().plusDays(20))
                .usageLimit(150)
                .build();

        AdminVoucherResponse response = voucherService.updateVoucher(100L, updateRequest);

        assertNotNull(response);
        assertEquals("Giảm 15% học phí siêu ưu đãi", response.getVoucherName());
        assertEquals(new BigDecimal("15.00"), response.getDiscountValue());
        assertEquals(150, response.getUsageLimit());
    }

    @Test
    void testUpdateVoucher_UsageLimitLessThanUsedCount_ThrowsException() {
        percentVoucher.setUsedCount(25);
        when(promotionVoucherRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(percentVoucher));

        UpdateVoucherRequest updateRequest = UpdateVoucherRequest.builder()
                .voucherName("Cập nhật giảm giá")
                .discountType(DiscountType.PERCENT)
                .discountValue(new BigDecimal("10.00"))
                .startDate(LocalDateTime.now().minusDays(1))
                .endDate(LocalDateTime.now().plusDays(10))
                .usageLimit(20) // 20 < 25 (usedCount)
                .build();

        AppException ex = assertThrows(AppException.class, () -> voucherService.updateVoucher(100L, updateRequest));
        assertEquals(ErrorCode.VOUCHER_USAGE_LIMIT_INVALID, ex.getErrorCode());
    }

    @Test
    void testDeleteVoucher_Success() {
        when(promotionVoucherRepository.findByIdAndIsDeletedFalse(100L)).thenReturn(Optional.of(percentVoucher));
        when(promotionVoucherRepository.save(any(PromotionVoucher.class))).thenAnswer(inv -> inv.getArgument(0));

        voucherService.deleteVoucher(100L);

        assertTrue(percentVoucher.isDeleted());
        assertEquals(VoucherStatus.DISABLED, percentVoucher.getStatus());
        verify(promotionVoucherRepository).save(percentVoucher);
    }

    @Test
    void testDeleteVoucher_NotFound_ThrowsException() {
        when(promotionVoucherRepository.findByIdAndIsDeletedFalse(999L)).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> voucherService.deleteVoucher(999L));
        assertEquals(ErrorCode.VOUCHER_NOT_FOUND, ex.getErrorCode());
    }
}

