package com.phungvanlong.trektoeic.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.payment.sepay.SepayProperties;
import com.phungvanlong.trektoeic.payment.dto.request.InitSepayPaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.repository.PaymentMethodRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentReceiptRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentWebhookLogRepository;
import com.phungvanlong.trektoeic.payment.service.impl.PaymentServiceImpl;
import com.phungvanlong.trektoeic.payment.mapper.PaymentMapper;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGatewayRegistry;
import com.phungvanlong.trektoeic.enrollment.service.EnrollmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceConcurrencyTest {

        @Mock
        private PaymentTransactionRepository transactionRepository;

        @Mock
        private PaymentMethodRepository methodRepository;

        @Mock
        private PaymentWebhookLogRepository webhookLogRepository;

        @Mock
        private PaymentReceiptRepository receiptRepository;

        @Mock
        private CourseEnrollmentRepository enrollmentRepository;

        @Mock
        private CourseClassRepository courseClassRepository;

        @Mock
        private AccountRepository accountRepository;

        @Mock
        private EnrollmentService enrollmentService;

        @Mock
        private PaymentGatewayRegistry paymentGatewayRegistry;

        @Spy
        private PaymentMapper paymentMapper = org.mapstruct.factory.Mappers.getMapper(PaymentMapper.class);

        @Spy
        private SepayProperties sepayProperties = new SepayProperties();

        @Spy
        private ObjectMapper objectMapper = new ObjectMapper();

        @InjectMocks
        private PaymentServiceImpl paymentService;

        private CourseEnrollment testEnrollment;
        private Account testAccount;
        private PaymentTransaction activePendingTx;

        @BeforeEach
        void setUp() {
                sepayProperties.setSecretKey("test_secret_key");
                sepayProperties.setMerchantId("MERCHANT_001");
                sepayProperties.setOrderPrefix("TOEIC_");
                sepayProperties.setTransactionTimeoutMinutes(15);
                sepayProperties.setCheckoutUrl("https://sandbox.sepay.vn/checkout");
                sepayProperties.setReturnUrl("http://localhost:4200/payment/success");
                sepayProperties.setCancelUrl("http://localhost:4200/payment/cancel");
                Course course = Course.builder()
                                .id(1L)
                                .courseName("TOEIC 650+")
                                .build();

                CourseClass courseClass = CourseClass.builder()
                                .id(10L)
                                .className("TOEIC K10")
                                .course(course)
                                .build();

                testAccount = Account.builder()
                                .id(100L)
                                .email("student@trektoeic.com")
                                .build();

                testEnrollment = CourseEnrollment.builder()
                                .id(50L)
                                .enrollmentCode("DK20261120001")
                                .courseClass(courseClass)
                                .accountId(100L)
                                .studentName("Nguyen Van A")
                                .studentEmail("student@trektoeic.com")
                                .studentPhone("0987654321")
                                .finalFee(new BigDecimal("1500000"))
                                .status(EnrollmentStatus.PENDING_PAYMENT)
                                .build();

                activePendingTx = PaymentTransaction.builder()
                                .id(200L)
                                .transactionCode("TXN_ACTIVE_123")
                                .referenceCode("TOEIC_DK20261120001_999")
                                .enrollment(testEnrollment)
                                .account(testAccount)
                                .amount(new BigDecimal("1500000"))
                                .status(PaymentStatus.PENDING)
                                .checkoutUrl("https://sandbox.sepay.vn/checkout?session=existing")
                                .expiresAt(LocalDateTime.now().plusMinutes(10))
                                .build();
        }

        @Test
        @DisplayName("Should reuse active pending transaction on concurrent checkout initialization")
        void shouldReuseActivePendingTransaction() {
                InitSepayPaymentRequest request = InitSepayPaymentRequest.builder()
                                .enrollmentCode("DK20261120001")
                                .paymentMethod("BANK_TRANSFER")
                                .build();

                when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse("DK20261120001"))
                                .thenReturn(Optional.of(testEnrollment));
                when(accountRepository.findById(100L)).thenReturn(Optional.of(testAccount));
                when(transactionRepository.findFirstByEnrollmentIdAndMethodMethodCodeAndStatusAndExpiresAtAfter(
                                eq(50L), eq("SEPAY_SANDBOX"), eq(PaymentStatus.PENDING), any(LocalDateTime.class)))
                                .thenReturn(Optional.of(activePendingTx));

                SepayInitResponse response = paymentService.initSepayCheckout(100L, request);

                assertNotNull(response);
                assertEquals("TXN_ACTIVE_123", response.getTransactionCode());
                assertEquals("TOEIC_DK20261120001_999", response.getReferenceCode());
                assertEquals("https://sandbox.sepay.vn/checkout?session=existing", response.getCheckoutUrl());

                // Verify that no new transaction was saved
                verify(transactionRepository, never()).save(any(PaymentTransaction.class));
        }
}
