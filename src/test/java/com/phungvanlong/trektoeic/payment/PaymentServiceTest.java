package com.phungvanlong.trektoeic.payment;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.service.EnrollmentService;
import com.phungvanlong.trektoeic.payment.sepay.SepayProperties;
import com.phungvanlong.trektoeic.payment.sepay.SePayPaymentGateway;
import com.phungvanlong.trektoeic.payment.dto.request.InitSepayPaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.request.SepayWebhookPayload;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.dto.PaymentResponse;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGatewayRegistry;
import com.phungvanlong.trektoeic.payment.gateway.PaymentWebhookGateway;
import com.phungvanlong.trektoeic.payment.cash.CashPaymentGateway;
import com.phungvanlong.trektoeic.payment.entity.PaymentMethod;
import com.phungvanlong.trektoeic.payment.entity.PaymentReceipt;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.entity.PaymentWebhookLog;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.enums.ReconciliationType;
import com.phungvanlong.trektoeic.payment.mapper.PaymentMapper;
import com.phungvanlong.trektoeic.payment.repository.PaymentMethodRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentReceiptRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentWebhookLogRepository;
import com.phungvanlong.trektoeic.payment.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentTransactionRepository transactionRepository;

    @Mock
    private PaymentMethodRepository methodRepository;

    @Mock
    private PaymentWebhookLogRepository webhookLogRepository;

    @Mock
    private PaymentReceiptRepository receiptRepository;

    @Mock
    private PaymentGatewayRegistry paymentGatewayRegistry;

    @Mock
    private SePayPaymentGateway sepayGateway;

    @Mock
    private PaymentWebhookGateway sepayWebhookGateway;

    @Mock
    private CashPaymentGateway cashPaymentGateway;

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private EnrollmentService enrollmentService;

    @Mock
    private CourseClassRepository courseClassRepository;

    @Mock
    private AccountRepository accountRepository;

    @Spy
    private SepayProperties sepayProperties = new SepayProperties();

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @Spy
    private PaymentMapper paymentMapper = org.mapstruct.factory.Mappers.getMapper(PaymentMapper.class);

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private Account mockAccount;
    private CourseEnrollment mockEnrollment;
    private PaymentMethod mockMethod;
    private PaymentTransaction mockTransaction;

    @BeforeEach
    void setUp() {
        sepayProperties.setMerchantId("SP-TEST-N98359A");
        sepayProperties.setSecretKey("spsk_test_GvrYYPFg5NE14eJJ3TwKEzMf2TQJ3KXH");
        sepayProperties.setApiToken("test-token-123");
        sepayProperties.setCheckoutUrl("https://pay-sandbox.sepay.vn/v1/checkout");
        sepayProperties.setReturnUrl("http://localhost:4200/payment/result");
        sepayProperties.setCancelUrl("http://localhost:4200/payment/cancel");
        sepayProperties.setOrderPrefix("TOEIC_");
        sepayProperties.setTransactionTimeoutMinutes(15);

        lenient().when(paymentGatewayRegistry.require("SEPAY_SANDBOX", SePayPaymentGateway.class)).thenReturn(sepayGateway);
        lenient().when(paymentGatewayRegistry.require("SEPAY_SANDBOX", PaymentWebhookGateway.class))
                .thenReturn(sepayWebhookGateway);
        lenient().when(paymentGatewayRegistry.require("CASH", CashPaymentGateway.class)).thenReturn(cashPaymentGateway);
        lenient().when(sepayGateway.createPayment(any())).thenReturn(PaymentResponse.checkoutUrl(
                "https://pay-sandbox.sepay.vn/v1/checkout?merchant=SP-TEST-N98359A&order_invoice_number=TOEIC_DK202611001&signature=test"));
        lenient().when(sepayWebhookGateway.verifyWebhook(any())).thenReturn(
                new PaymentWebhookResult(true, "event", "reference", BigDecimal.ZERO, null, true, null));
        mockAccount = Account.builder()
                .id(1L)
                .email("student@trektoeic.com")
                .build();

        Course mockCourse = Course.builder()
                .id(10L)
                .courseName("TOEIC Intensive 650+")
                .build();

        CourseClass mockClass = CourseClass.builder()
                .id(100L)
                .className("TOEIC650-T246")
                .course(mockCourse)
                .build();

        mockEnrollment = CourseEnrollment.builder()
                .id(50L)
                .enrollmentCode("DK202611001")
                .accountId(1L)
                .courseClass(mockClass)
                .studentName("Nguyen Van A")
                .studentEmail("student@trektoeic.com")
                .studentPhone("0987654321")
                .finalFee(new BigDecimal("2800000.00"))
                .status(EnrollmentStatus.PENDING_PAYMENT)
                .build();

        mockMethod = PaymentMethod.builder()
                .id(1)
                .methodCode("SEPAY_SANDBOX")
                .methodName("Cổng thanh toán SePay Sandbox")
                .isActive(true)
                .build();
        lenient().when(cashPaymentGateway.getOrCreatePaymentMethod()).thenReturn(mockMethod);

        mockTransaction = PaymentTransaction.builder()
                .id(500L)
                .transactionCode("TXN1700000000")
                .enrollment(mockEnrollment)
                .account(mockAccount)
                .method(mockMethod)
                .amount(new BigDecimal("2800000.00"))
                .referenceCode("TOEIC_DK202611001")
                .status(PaymentStatus.PENDING)
                .checkoutUrl("https://pay-sandbox.sepay.vn/v1/checkout/init?order_code=TOEIC_DK202611001")
                .expiresAt(LocalDateTime.now().plusMinutes(15))
                .build();
    }

    @Test
    @DisplayName("initSepayCheckout - Successfully generates checkout URL and pending transaction")
    void testInitSepayCheckout_Success() {
        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse("DK202611001"))
                .thenReturn(Optional.of(mockEnrollment));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(mockAccount));
        when(methodRepository.findByMethodCode("SEPAY_SANDBOX")).thenReturn(Optional.of(mockMethod));
        when(transactionRepository.save(any(PaymentTransaction.class))).thenAnswer(i -> i.getArgument(0));

        InitSepayPaymentRequest req = InitSepayPaymentRequest.builder()
                .enrollmentCode("DK202611001")
                .note("Hoc phi test")
                .build();
        SepayInitResponse resp = paymentService.initSepayCheckout(1L, req);

        assertNotNull(resp);
        assertNotNull(resp.getCheckoutUrl());
        assertTrue(resp.getCheckoutUrl().contains("https://pay-sandbox.sepay.vn/v1/checkout"));
        assertTrue(resp.getCheckoutUrl().contains("merchant=SP-TEST-N98359A"));
        assertTrue(resp.getCheckoutUrl().contains("order_invoice_number=TOEIC_DK202611001"));
        assertTrue(resp.getCheckoutUrl().contains("signature="));
        assertEquals("DK202611001", resp.getEnrollmentCode());
        assertEquals("TOEIC Intensive 650+", resp.getCourseName());
        verify(transactionRepository).save(any(PaymentTransaction.class));
    }

    @Test
    void testInitSepayCheckoutDoesNotOutliveSeatHold() {
        LocalDateTime holdExpiresAt = LocalDateTime.now().plusMinutes(3);
        mockEnrollment.setHoldExpiresAt(holdExpiresAt);
        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse("DK202611001"))
                .thenReturn(Optional.of(mockEnrollment));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(mockAccount));
        when(methodRepository.findByMethodCode("SEPAY_SANDBOX")).thenReturn(Optional.of(mockMethod));
        when(transactionRepository.save(any(PaymentTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.initSepayCheckout(1L, InitSepayPaymentRequest.builder()
                .enrollmentCode("DK202611001")
                .build());

        ArgumentCaptor<PaymentTransaction> transaction = ArgumentCaptor.forClass(PaymentTransaction.class);
        verify(transactionRepository).save(transaction.capture());
        assertEquals(holdExpiresAt, transaction.getValue().getExpiresAt());
    }

    @Test
    @DisplayName("initSepayCheckout - Throws exception when enrollment is already PAID")
    void testInitSepayCheckout_AlreadyPaid_ThrowsException() {
        mockEnrollment.setStatus(EnrollmentStatus.PAID);
        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse("DK202611001"))
                .thenReturn(Optional.of(mockEnrollment));

        InitSepayPaymentRequest req = InitSepayPaymentRequest.builder()
                .enrollmentCode("DK202611001")
                .build();
        AppException ex = assertThrows(AppException.class, () ->
                paymentService.initSepayCheckout(1L, req)
        );

        assertEquals(ErrorCode.ENROLLMENT_ALREADY_CONFIRMED, ex.getErrorCode());
    }

    @Test
    @DisplayName("processSepayWebhook - Successfully confirms payment when amount matches")
    void testProcessSepayWebhook_Success() {
        when(webhookLogRepository.existsByIdempotencyKey("SEPAY_9999")).thenReturn(false);
        when(transactionRepository.findByReferenceCode("TOEIC_DK202611001")).thenReturn(Optional.of(mockTransaction));
        when(transactionRepository.findByIdWithLock(500L)).thenReturn(Optional.of(mockTransaction));
        when(receiptRepository.findByTransactionId(500L)).thenReturn(Optional.empty());

        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(9999L)
                .gateway("MBBank")
                .transactionDate("2026-11-19 14:30:00")
                .accountNumber("0123456789")
                .content("TOEIC_DK202611001")
                .transferAmount(new BigDecimal("2800000.00"))
                .referenceCode("MB.9999")
                .build();

        Map<String, Object> result = paymentService.processSepayWebhook("Apikey test-token-123", payload, "{}");

        assertNotNull(result);
        assertEquals(true, result.get("success"));
        assertEquals(PaymentStatus.SUCCESS, mockTransaction.getStatus());
        verify(enrollmentService).confirmPayment(mockEnrollment.getEnrollmentCode());
        verify(receiptRepository).save(any(PaymentReceipt.class));
        verify(webhookLogRepository).save(any(PaymentWebhookLog.class));
    }

    @Test
    @DisplayName("processSepayWebhook - Ignores duplicate webhook (Idempotency)")
    void testProcessSepayWebhook_Duplicate_Ignored() {
        when(webhookLogRepository.existsByIdempotencyKey("SEPAY_9999")).thenReturn(true);

        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(9999L)
                .transferAmount(new BigDecimal("2800000.00"))
                .build();

        Map<String, Object> result = paymentService.processSepayWebhook("Apikey test-token-123", payload, "{}");

        assertNotNull(result);
        assertEquals(true, result.get("success"));
        assertEquals("Ignored duplicate webhook", result.get("message"));
        verify(transactionRepository, never()).save(any());
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("processSepayWebhook - Sets MANUAL_REVIEW when transferred amount is less than expected")
    void testProcessSepayWebhook_InsufficientAmount_ManualReview() {
        when(webhookLogRepository.existsByIdempotencyKey("SEPAY_8888")).thenReturn(false);
        when(transactionRepository.findByReferenceCode("TOEIC_DK202611001")).thenReturn(Optional.of(mockTransaction));
        when(transactionRepository.findByIdWithLock(500L)).thenReturn(Optional.of(mockTransaction));

        SepayWebhookPayload payload = SepayWebhookPayload.builder()
                .id(8888L)
                .content("TOEIC_DK202611001")
                .transferAmount(new BigDecimal("1000000.00")) // less than 2,800,000
                .build();

        Map<String, Object> result = paymentService.processSepayWebhook("Apikey test-token-123", payload, "{}");

        assertNotNull(result);
        assertEquals(true, result.get("success"));
        assertEquals(PaymentStatus.MANUAL_REVIEW, mockTransaction.getStatus());
        assertNotEquals(EnrollmentStatus.PAID, mockEnrollment.getStatus());
        verify(receiptRepository, never()).save(any());
    }

    @Test
    @DisplayName("manualConfirmTransaction - Admin manually marks transaction and enrollment as PAID")
    void testManualConfirmTransaction_Success() {
        when(transactionRepository.findById(500L)).thenReturn(Optional.of(mockTransaction));
        when(transactionRepository.findByIdWithLock(500L)).thenReturn(Optional.of(mockTransaction));
        when(enrollmentRepository.findByIdWithLock(50L)).thenReturn(Optional.of(mockEnrollment));
        when(transactionRepository.save(any(PaymentTransaction.class))).thenAnswer(i -> i.getArgument(0));
        when(receiptRepository.findByTransactionId(500L)).thenReturn(Optional.empty());

        Account admin = Account.builder().id(99L).email("admin@trektoeic.com").phoneNumber("0987654321").passwordHash("hash").build();
        when(accountRepository.findById(99L)).thenReturn(Optional.of(admin));

        PaymentTransactionResponse resp = paymentService.manualConfirmTransaction(500L, 99L, "Duyệt thủ công sau khi học viên nộp tiền mặt");

        assertNotNull(resp);
        assertEquals(PaymentStatus.SUCCESS, resp.getStatus());
        assertEquals(ReconciliationType.MANUAL, mockTransaction.getReconciliationType());
        assertEquals(admin, mockTransaction.getReconciledBy());
        assertNotNull(mockTransaction.getReconciledAt());
        verify(enrollmentService).confirmPayment(mockEnrollment.getEnrollmentCode());
        verify(receiptRepository).save(any(PaymentReceipt.class));
    }

    @Test
    @DisplayName("initCashCheckout - Initializes cash payment transaction successfully")
    void testInitCashCheckout_Success() {
        InitSepayPaymentRequest request = InitSepayPaymentRequest.builder()
                .enrollmentCode(mockEnrollment.getEnrollmentCode())
                .note("Học viên đóng tiền mặt tại trung tâm")
                .build();

        PaymentMethod cashMethod = PaymentMethod.builder()
                .methodCode("CASH")
                .methodName("Thanh toán tiền mặt tại quầy")
                .build();

        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(mockEnrollment.getEnrollmentCode()))
                .thenReturn(Optional.of(mockEnrollment));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(mockAccount));
        when(transactionRepository.findFirstByEnrollmentIdAndStatusAndExpiresAtAfter(eq(mockEnrollment.getId()), eq(PaymentStatus.PENDING), any()))
                .thenReturn(Optional.empty());
        when(cashPaymentGateway.getOrCreatePaymentMethod()).thenReturn(cashMethod);
        when(transactionRepository.save(any(PaymentTransaction.class))).thenAnswer(i -> {
            PaymentTransaction tx = i.getArgument(0);
            tx.setId(777L);
            return tx;
        });

        SepayInitResponse resp = paymentService.initCashCheckout(1L, request);

        assertNotNull(resp);
        assertEquals(mockEnrollment.getEnrollmentCode(), resp.getEnrollmentCode());
        assertEquals(mockEnrollment.getFinalFee(), resp.getAmount());
        verify(transactionRepository).save(argThat(tx ->
                tx.getReconciliationType() == ReconciliationType.PENDING_MANUAL &&
                tx.getStatus() == PaymentStatus.PENDING &&
                "CASH".equals(tx.getMethod().getMethodCode())
        ));
    }
}
