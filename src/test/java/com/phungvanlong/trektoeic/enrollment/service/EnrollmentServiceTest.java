package com.phungvanlong.trektoeic.enrollment.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.ClassRegistrationWindow;
import com.phungvanlong.trektoeic.enrollment.dto.request.CreateEnrollmentRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.EnrollmentResponse;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.event.EnrollmentCreatedEvent;
import com.phungvanlong.trektoeic.enrollment.mapper.EnrollmentMapper;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import com.phungvanlong.trektoeic.enrollment.service.impl.EnrollmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private CourseClassRepository courseClassRepository;

    @Mock
    private PromotionVoucherRepository promotionVoucherRepository;

    @Mock
    private VoucherService voucherService;

    @Mock
    private EnrollmentMapper enrollmentMapper;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ClassRegistrationWindow registrationWindow;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    private Course testCourse;
    private CourseClass testClass;
    private CreateEnrollmentRequest validRequest;

    @BeforeEach
    void setUp() {
        lenient().when(registrationWindow.isClosed(any())).thenReturn(false);
        testCourse = Course.builder()
                .id(1L)
                .courseName("Khóa TOEIC Chuyên Sâu 650+")
                .originalFee(new BigDecimal("4500000.00"))
                .discountedFee(new BigDecimal("3990000.00"))
                .build();

        testClass = CourseClass.builder()
                .id(10L)
                .course(testCourse)
                .classCode("TOEIC-650-K01")
                .className("Lớp TOEIC 650 K01")
                .scheduleText("Tối 2-4-6 (19:30 - 21:00)")
                .maxStudents(30)
                .currentStudents(20)
                .status(ClassStatus.OPEN)
                .build();

        validRequest = CreateEnrollmentRequest.builder()
                .classId(10L)
                .studentName("Nguyễn Văn A")
                .studentPhone("0987654321")
                .studentEmail("nguyenvana@gmail.com")
                .termsAgreed(true)
                .build();
    }

    @Test
    void createEnrollmentRejectsAtCutoff() {
        testClass.setStartDate(LocalDate.of(2027, 1, 10));
        when(courseClassRepository.findByIdWithLock(10L)).thenReturn(Optional.of(testClass));
        when(registrationWindow.isClosed(testClass.getStartDate())).thenReturn(true);

        AppException exception = assertThrows(AppException.class,
                () -> enrollmentService.createEnrollment(1L, validRequest));

        assertEquals(ErrorCode.CLASS_NOT_OPEN, exception.getErrorCode());
        verify(enrollmentRepository, never()).save(any(CourseEnrollment.class));
    }

    @Test
    void createEnrollmentUsesCutoffAsHoldExpiry() {
        testClass.setStartDate(LocalDate.of(2027, 1, 10));
        LocalDateTime expectedExpiry = LocalDateTime.of(2027, 1, 9, 0, 0);
        when(registrationWindow.currentTime()).thenReturn(LocalDateTime.of(2027, 1, 8, 12, 0));
        when(registrationWindow.holdExpiresAt(eq(testClass.getStartDate()), any())).thenReturn(expectedExpiry);
        when(courseClassRepository.findByIdWithLock(10L)).thenReturn(Optional.of(testClass));
        when(enrollmentRepository.existsActiveEnrollment(eq(10L), eq(1L), eq("nguyenvana@gmail.com"), eq("0987654321"), any()))
                .thenReturn(false);
        when(enrollmentRepository.existsByEnrollmentCode(any())).thenReturn(false);
        when(enrollmentRepository.save(any(CourseEnrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(enrollmentMapper.toResponse(any())).thenReturn(EnrollmentResponse.builder().build());

        enrollmentService.createEnrollment(1L, validRequest);

        ArgumentCaptor<CourseEnrollment> captor = ArgumentCaptor.forClass(CourseEnrollment.class);
        verify(enrollmentRepository).save(captor.capture());
        assertEquals(expectedExpiry, captor.getValue().getHoldExpiresAt());
        verify(registrationWindow).holdExpiresAt(eq(testClass.getStartDate()), any());
    }

    @Test
    void testCreateEnrollment_Success_WithoutVoucher() {
        when(enrollmentRepository.existsActiveEnrollment(eq(10L), eq(1L), eq("nguyenvana@gmail.com"), eq("0987654321"), any()))
                .thenReturn(false);
        when(courseClassRepository.findByIdWithLock(10L)).thenReturn(Optional.of(testClass));
        when(enrollmentRepository.existsByEnrollmentCode(any())).thenReturn(false);

        CourseEnrollment savedEnrollment = CourseEnrollment.builder()
                .id(50L)
                .enrollmentCode("DK202411001")
                .courseClass(testClass)
                .studentName("Nguyễn Văn A")
                .studentEmail("nguyenvana@gmail.com")
                .studentPhone("0987654321")
                .originalFee(new BigDecimal("3990000.00"))
                .discountAmount(BigDecimal.ZERO)
                .finalFee(new BigDecimal("3990000.00"))
                .status(EnrollmentStatus.PENDING_PAYMENT)
                .build();

        when(enrollmentRepository.save(any(CourseEnrollment.class))).thenReturn(savedEnrollment);
        when(enrollmentMapper.toResponse(savedEnrollment)).thenReturn(
                EnrollmentResponse.builder().id(50L).enrollmentCode("DK202411001").finalFee(new BigDecimal("3990000.00")).build()
        );

        EnrollmentResponse response = enrollmentService.createEnrollment(1L, validRequest);

        assertNotNull(response);
        assertEquals("DK202411001", response.getEnrollmentCode());
        assertEquals(21, testClass.getCurrentStudents()); // Seat count incremented
        verify(courseClassRepository).save(testClass);
        verify(eventPublisher).publishEvent(any(EnrollmentCreatedEvent.class));
    }

    @Test
    void testCreateEnrollment_Success_WithVoucher() {
        validRequest.setVoucherCode("TREK10");

        PromotionVoucher voucher = PromotionVoucher.builder()
                .id(100L)
                .voucherCode("TREK10")
                .usedCount(5)
                .build();

        when(enrollmentRepository.existsActiveEnrollment(eq(10L), eq(1L), eq("nguyenvana@gmail.com"), eq("0987654321"), any()))
                .thenReturn(false);
        when(courseClassRepository.findByIdWithLock(10L)).thenReturn(Optional.of(testClass));
        when(voucherService.validateAndLockVoucher("TREK10", new BigDecimal("3990000.00"))).thenReturn(voucher);
        when(voucherService.calculateDiscountAmount(voucher, new BigDecimal("3990000.00"))).thenReturn(new BigDecimal("399000.00"));
        when(enrollmentRepository.existsByEnrollmentCode(any())).thenReturn(false);

        CourseEnrollment savedEnrollment = CourseEnrollment.builder()
                .id(51L)
                .enrollmentCode("DK202411002")
                .courseClass(testClass)
                .voucher(voucher)
                .finalFee(new BigDecimal("3591000.00"))
                .build();

        when(enrollmentRepository.save(any(CourseEnrollment.class))).thenReturn(savedEnrollment);
        when(enrollmentMapper.toResponse(savedEnrollment)).thenReturn(
                EnrollmentResponse.builder().id(51L).enrollmentCode("DK202411002").finalFee(new BigDecimal("3591000.00")).build()
        );

        EnrollmentResponse response = enrollmentService.createEnrollment(1L, validRequest);

        assertNotNull(response);
        assertEquals(6, voucher.getUsedCount()); // Voucher usage incremented
        verify(promotionVoucherRepository).save(voucher);
    }

    @Test
    void testCreateEnrollment_Unauthenticated_ThrowsException() {
        AppException ex = assertThrows(AppException.class, () -> enrollmentService.createEnrollment(null, validRequest));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    void testCreateEnrollment_TermsNotAgreed_ThrowsException() {
        validRequest.setTermsAgreed(false);

        AppException ex = assertThrows(AppException.class, () -> enrollmentService.createEnrollment(1L, validRequest));
        assertEquals(ErrorCode.TERMS_NOT_AGREED, ex.getErrorCode());
    }

    @Test
    void testCreateEnrollment_DuplicateActiveEnrollment_ThrowsException() {
        when(courseClassRepository.findByIdWithLock(10L)).thenReturn(Optional.of(testClass));
        when(enrollmentRepository.existsActiveEnrollment(eq(10L), eq(1L), eq("nguyenvana@gmail.com"), eq("0987654321"), any()))
                .thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> enrollmentService.createEnrollment(1L, validRequest));
        assertEquals(ErrorCode.ENROLLMENT_ALREADY_EXISTS, ex.getErrorCode());
    }

    @Test
    void testCreateEnrollment_ClassFull_ThrowsException() {
        testClass.setCurrentStudents(30);
        when(courseClassRepository.findByIdWithLock(10L)).thenReturn(Optional.of(testClass));

        AppException ex = assertThrows(AppException.class, () -> enrollmentService.createEnrollment(1L, validRequest));
        assertEquals(ErrorCode.CLASS_FULL, ex.getErrorCode());
    }

    @Test
    void testCreateEnrollment_ClassNotOpen_ThrowsException() {
        testClass.setStatus(ClassStatus.CLOSED);
        when(courseClassRepository.findByIdWithLock(10L)).thenReturn(Optional.of(testClass));

        AppException ex = assertThrows(AppException.class, () -> enrollmentService.createEnrollment(1L, validRequest));
        assertEquals(ErrorCode.CLASS_NOT_OPEN, ex.getErrorCode());
    }

    @Test
    void testGetEnrollmentByCode_Success() {
        CourseEnrollment enrollment = CourseEnrollment.builder()
                .id(50L)
                .enrollmentCode("DK202411001")
                .build();

        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse("DK202411001")).thenReturn(Optional.of(enrollment));
        when(enrollmentMapper.toResponse(enrollment)).thenReturn(
                EnrollmentResponse.builder().id(50L).enrollmentCode("DK202411001").build()
        );

        EnrollmentResponse response = enrollmentService.getEnrollmentByCode("DK202411001");

        assertNotNull(response);
        assertEquals("DK202411001", response.getEnrollmentCode());
    }

    @Test
    void testGetEnrollmentByCode_NotFound_ThrowsException() {
        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse("NONEXIST")).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> enrollmentService.getEnrollmentByCode("NONEXIST"));
        assertEquals(ErrorCode.ENROLLMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void testGetMyEnrollments_Unauthorized_ThrowsException() {
        AppException ex = assertThrows(AppException.class, () -> enrollmentService.getMyEnrollments(null, null));
        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }
}

