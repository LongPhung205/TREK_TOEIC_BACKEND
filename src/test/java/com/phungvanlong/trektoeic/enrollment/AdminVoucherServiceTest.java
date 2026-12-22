package com.phungvanlong.trektoeic.enrollment;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.enrollment.dto.request.CreateVoucherRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.AdminVoucherResponse;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import com.phungvanlong.trektoeic.enrollment.mapper.EnrollmentMapper;
import com.phungvanlong.trektoeic.enrollment.enums.DiscountType;
import com.phungvanlong.trektoeic.enrollment.enums.VoucherStatus;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import com.phungvanlong.trektoeic.enrollment.service.impl.VoucherServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminVoucherServiceTest {

    @Mock
    private PromotionVoucherRepository promotionVoucherRepository;

    @Spy
    private EnrollmentMapper enrollmentMapper = org.mapstruct.factory.Mappers.getMapper(EnrollmentMapper.class);

    @InjectMocks
    private VoucherServiceImpl voucherService;

    @Test
    @DisplayName("Admin: Lấy danh sách toàn bộ vouchers thành công")
    void testGetAllVouchers_Success() {
        PromotionVoucher voucher = PromotionVoucher.builder()
                .id(1L)
                .voucherCode("SALE2026")
                .voucherName("Giảm giá 2026")
                .discountType(DiscountType.PERCENT)
                .discountValue(new BigDecimal("15.00"))
                .startDate(LocalDateTime.now().minusDays(1))
                .endDate(LocalDateTime.now().plusDays(30))
                .usageLimit(100)
                .usedCount(5)
                .status(VoucherStatus.ACTIVE)
                .build();

        when(promotionVoucherRepository.findAllByIsDeletedFalseOrderByCreatedAtDesc())
                .thenReturn(List.of(voucher));

        List<AdminVoucherResponse> result = voucherService.getAllVouchers();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("SALE2026", result.get(0).getVoucherCode());
        assertEquals(95, result.get(0).getRemainingUsage());
        assertTrue(result.get(0).isActive());
    }

    @Test
    @DisplayName("Admin: Tạo voucher mới thành công")
    void testCreateVoucher_Success() {
        CreateVoucherRequest request = CreateVoucherRequest.builder()
                .voucherCode("TOEICNEW")
                .voucherName("Chào mừng học viên mới")
                .discountType(DiscountType.PERCENT)
                .discountValue(new BigDecimal("10.00"))
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now().plusDays(15))
                .usageLimit(50)
                .build();

        PromotionVoucher savedVoucher = PromotionVoucher.builder()
                .id(2L)
                .voucherCode("TOEICNEW")
                .voucherName("Chào mừng học viên mới")
                .discountType(DiscountType.PERCENT)
                .discountValue(new BigDecimal("10.00"))
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .usageLimit(50)
                .usedCount(0)
                .status(VoucherStatus.ACTIVE)
                .build();

        when(promotionVoucherRepository.existsByVoucherCodeAndIsDeletedFalse("TOEICNEW")).thenReturn(false);
        when(promotionVoucherRepository.save(any(PromotionVoucher.class))).thenReturn(savedVoucher);

        AdminVoucherResponse result = voucherService.createVoucher(request);

        assertNotNull(result);
        assertEquals("TOEICNEW", result.getVoucherCode());
        assertEquals(VoucherStatus.ACTIVE, result.getStatus());
        verify(promotionVoucherRepository).save(any(PromotionVoucher.class));
    }

    @Test
    @DisplayName("Admin: Ném VOUCHER_CODE_EXISTED khi tạo voucher với mã đã tồn tại")
    void testCreateVoucher_DuplicateCode_ThrowsException() {
        CreateVoucherRequest request = CreateVoucherRequest.builder()
                .voucherCode("EXISTING")
                .build();

        when(promotionVoucherRepository.existsByVoucherCodeAndIsDeletedFalse("EXISTING")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> voucherService.createVoucher(request));
        assertEquals(ErrorCode.VOUCHER_CODE_EXISTED, ex.getErrorCode());
    }

    @Test
    @DisplayName("Admin: Bật/Tắt trạng thái kích hoạt voucher thành công")
    void testToggleVoucherStatus_Success() {
        PromotionVoucher voucher = PromotionVoucher.builder()
                .id(1L)
                .voucherCode("SALE10")
                .startDate(LocalDateTime.now())
                .endDate(LocalDateTime.now().plusDays(10))
                .status(VoucherStatus.ACTIVE)
                .build();

        when(promotionVoucherRepository.findByIdAndIsDeletedFalse(1L)).thenReturn(Optional.of(voucher));
        when(promotionVoucherRepository.save(any(PromotionVoucher.class))).thenAnswer(i -> i.getArgument(0));

        AdminVoucherResponse result = voucherService.toggleVoucherStatus(1L);

        assertEquals(VoucherStatus.DISABLED, result.getStatus());
    }
}

