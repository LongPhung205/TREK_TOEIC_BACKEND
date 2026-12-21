package com.phungvanlong.trektoeic.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.payment.sepay.SepayProperties;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookRequest;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGatewayRegistry;
import com.phungvanlong.trektoeic.payment.gateway.PaymentWebhookGateway;
import com.phungvanlong.trektoeic.payment.dto.request.SepayWebhookPayload;
import com.phungvanlong.trektoeic.payment.entity.PaymentReceipt;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.entity.PaymentWebhookLog;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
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
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class PaymentWebhookConcurrencyTest {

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

        @Spy
        private SepayProperties sepayProperties = new SepayProperties();

        @Spy
        private ObjectMapper objectMapper = new ObjectMapper();

        @Mock
        private PaymentGatewayRegistry gatewayRegistry;

        @Mock
        private PaymentWebhookGateway sepayGateway;

        @InjectMocks
        private PaymentServiceImpl paymentService;

        private PaymentTransaction testTransaction;
        private CourseEnrollment testEnrollment;
        private CourseClass testClass;

        @BeforeEach
        void setUp() {
                sepayProperties.setApiToken("test-webhook-token");
                lenient().when(gatewayRegistry.require("SEPAY_SANDBOX", PaymentWebhookGateway.class)).thenReturn(sepayGateway);
                lenient().when(sepayGateway.verifyWebhook(any())).thenAnswer(invocation -> {
                        PaymentWebhookRequest request = invocation.getArgument(0);
                        return new PaymentWebhookResult(true, "event", "ref", BigDecimal.ZERO, null, true, request.payload());
                });
                Course course = Course.builder().id(1L).courseName("TOEIC Master").build();
                testClass = CourseClass.builder()
                                .id(10L)
                                .classCode("TOEIC_K10")
                                .course(course)
                                .maxStudents(25)
                                .currentStudents(24)
                                .status(ClassStatus.OPEN)
                                .build();

                testEnrollment = CourseEnrollment.builder()
                                .id(100L)
                                .enrollmentCode("DK20261120002")
                                .courseClass(testClass)
                                .studentName("Tran Van B")
                                .status(EnrollmentStatus.PENDING_PAYMENT)
                                .finalFee(new BigDecimal("2000000"))
                                .build();

                testTransaction = PaymentTransaction.builder()
                                .id(500L)
                                .transactionCode("TXN500")
                                .referenceCode("TOEIC_DK20261120002_123")
                                .enrollment(testEnrollment)
                                .amount(new BigDecimal("2000000"))
                                .status(PaymentStatus.PENDING)
                                .build();
        }

        @Test
        @DisplayName("Should handle concurrent duplicate webhook catching DataIntegrityViolationException on log insert")
        void shouldHandleConcurrentDuplicateWebhookGracefully() {
                SepayWebhookPayload payload = SepayWebhookPayload.builder()
                                .id(8888L)
                                .orderCode("TOEIC_DK20261120002_123")
                                .transferAmount(new BigDecimal("2000000"))
                                .build();

                when(webhookLogRepository.saveAndFlush(any(PaymentWebhookLog.class)))
                                .thenThrow(new DataIntegrityViolationException(
                                                "Duplicate key value violates unique constraint"));

                Map<String, Object> result = paymentService.processSepayWebhook("Apikey test-webhook-token", payload, "{}");

                assertNotNull(result);
                assertTrue((Boolean) result.get("success"));
                assertEquals("Ignored duplicate concurrent webhook", result.get("message"));
        }

        @Test
        @DisplayName("Should short-circuit if transaction is already marked SUCCESS concurrently")
        void shouldShortCircuitIfAlreadySuccess() {
                SepayWebhookPayload payload = SepayWebhookPayload.builder()
                                .id(8889L)
                                .orderCode("TOEIC_DK20261120002_123")
                                .transferAmount(new BigDecimal("2000000"))
                                .build();

                testTransaction.setStatus(PaymentStatus.SUCCESS);

                when(webhookLogRepository.saveAndFlush(any(PaymentWebhookLog.class)))
                                .thenReturn(new PaymentWebhookLog());
                when(transactionRepository.findByReferenceCode("TOEIC_DK20261120002_123"))
                                .thenReturn(Optional.of(testTransaction));
                when(transactionRepository.findByIdWithLock(500L))
                                .thenReturn(Optional.of(testTransaction));

                Map<String, Object> result = paymentService.processSepayWebhook("Apikey test-webhook-token", payload, "{}");

                assertNotNull(result);
                assertTrue((Boolean) result.get("success"));
                assertEquals("Transaction already confirmed", result.get("message"));

                // Make sure no new receipt was generated
                verify(receiptRepository, never()).save(any(PaymentReceipt.class));
        }

        @Test
        @DisplayName("Should prevent overbooking when late payment arrives for an expired enrollment and class is already FULL")
        void shouldPreventOverbookingOnLatePaymentWhenClassIsFull() {
                SepayWebhookPayload payload = SepayWebhookPayload.builder()
                                .id(8890L)
                                .orderCode("TOEIC_DK20261120002_123")
                                .transferAmount(new BigDecimal("2000000"))
                                .build();

                // Enrollment was already swept to EXPIRED
                testEnrollment.setStatus(EnrollmentStatus.EXPIRED);
                // And class was filled by another student in the meantime
                testClass.setCurrentStudents(25);
                testClass.setMaxStudents(25);
                testClass.setStatus(ClassStatus.FULL);

                when(webhookLogRepository.saveAndFlush(any(PaymentWebhookLog.class)))
                                .thenReturn(new PaymentWebhookLog());
                when(transactionRepository.findByReferenceCode("TOEIC_DK20261120002_123"))
                                .thenReturn(Optional.of(testTransaction));
                when(transactionRepository.findByIdWithLock(500L))
                                .thenReturn(Optional.of(testTransaction));
                Map<String, Object> result = paymentService.processSepayWebhook("Apikey test-webhook-token", payload, "{}");

                assertNotNull(result);
                assertTrue((Boolean) result.get("success"));
                assertEquals("Payment arrived after reservation expiry; sent to manual review", result.get("message"));

                // Transaction should be moved to MANUAL_REVIEW, NOT SUCCESS, to prevent class
                // overbooking
                assertEquals(PaymentStatus.MANUAL_REVIEW, testTransaction.getStatus());
                // Current students should NOT exceed maxStudents
                assertEquals(25, testClass.getCurrentStudents());
        }
}
