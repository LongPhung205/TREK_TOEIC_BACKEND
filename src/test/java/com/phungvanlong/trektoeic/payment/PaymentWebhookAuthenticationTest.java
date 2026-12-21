package com.phungvanlong.trektoeic.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.payment.sepay.SepayProperties;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookRequest;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGatewayRegistry;
import com.phungvanlong.trektoeic.payment.gateway.PaymentWebhookGateway;
import com.phungvanlong.trektoeic.payment.dto.request.SepayWebhookPayload;
import com.phungvanlong.trektoeic.payment.mapper.PaymentMapper;
import com.phungvanlong.trektoeic.payment.repository.PaymentMethodRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentReceiptRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentWebhookLogRepository;
import com.phungvanlong.trektoeic.payment.service.impl.PaymentServiceImpl;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class PaymentWebhookAuthenticationTest {
    @Mock private PaymentTransactionRepository transactions;
    @Mock private PaymentMethodRepository methods;
    @Mock private PaymentWebhookLogRepository webhookLogs;
    @Mock private PaymentReceiptRepository receipts;
    @Mock private CourseEnrollmentRepository enrollments;
    @Mock private CourseClassRepository classes;
    @Mock private AccountRepository accounts;
    @Spy private SepayProperties properties = new SepayProperties();
    @Spy private PaymentMapper mapper = org.mapstruct.factory.Mappers.getMapper(PaymentMapper.class);
    @Spy private ObjectMapper objectMapper = new ObjectMapper();
    @Mock private PaymentGatewayRegistry gatewayRegistry;
    @Mock private PaymentWebhookGateway sepayGateway;
    @InjectMocks private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        properties.setApiToken("configured-webhook-token");
        lenient().when(gatewayRegistry.require("SEPAY_SANDBOX", PaymentWebhookGateway.class)).thenReturn(sepayGateway);
        lenient().when(sepayGateway.verifyWebhook(any())).thenAnswer(invocation -> {
            PaymentWebhookRequest request = invocation.getArgument(0);
            if (!"Apikey configured-webhook-token".equals(request.authorizationHeader())) {
                throw new AppException(ErrorCode.UNAUTHORIZED);
            }
            return new PaymentWebhookResult(true, "event", "ref", BigDecimal.ZERO, null, true, request.payload());
        });
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsWebhookWithoutCredentialBeforeIdempotencyLookup() {
        AppException exception = assertThrows(AppException.class,
                () -> paymentService.processSepayWebhook(null, SepayWebhookPayload.builder().id(12L).build(), "{}"));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
        verify(webhookLogs, never()).existsByIdempotencyKey("SEPAY_12");
        verify(webhookLogs, never()).saveAndFlush(any());
    }

    @Test
    void rejectsWebhookWithWrongCredentialWithoutPersistingLog() {
        AppException exception = assertThrows(AppException.class,
                () -> paymentService.processSepayWebhook("Apikey wrong-token", SepayWebhookPayload.builder().id(13L).build(), "{}"));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
        verify(webhookLogs, never()).saveAndFlush(any());
    }

    @Test
    void studentCannotReadAnotherAccountsTransaction() {
        PaymentTransaction transaction = PaymentTransaction.builder()
                .id(5L)
                .transactionCode("TXN5")
                .account(Account.builder().id(1L).build())
                .status(PaymentStatus.PENDING)
                .amount(BigDecimal.TEN)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .build();
        when(transactions.findByTransactionCode("TXN5")).thenReturn(Optional.of(transaction));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                UserPrincipal.create(2L, "other@example.test", RoleType.STUDENT), null));

        AppException exception = assertThrows(AppException.class, () -> paymentService.getTransactionByCode("TXN5"));

        assertEquals(ErrorCode.ACCESS_DENIED, exception.getErrorCode());
    }

    @Test
    void studentTransactionResponseContainsNoAdminOrStudentPiiFields() {
        PaymentTransaction transaction = PaymentTransaction.builder()
                .id(6L)
                .transactionCode("TXN6")
                .account(Account.builder().id(2L).build())
                .status(PaymentStatus.PENDING)
                .amount(BigDecimal.TEN)
                .expiresAt(LocalDateTime.now().plusHours(1))
                .build();
        when(transactions.findByTransactionCode("TXN6")).thenReturn(Optional.of(transaction));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                UserPrincipal.create(2L, "student@example.test", RoleType.STUDENT), null));

        var response = paymentService.getTransactionByCode("TXN6");

        assertEquals("TXN6", response.getTransactionCode());
        assertNull(response.getStudentEmail());
        assertNull(response.getStudentPhone());
        assertNull(response.getReconciliationType());
        assertNull(response.getReconciledByName());
    }

    @Test
    void manualConfirmKeepsExpiredEnrollmentInManualReview() {
        assertLateManualConfirmationDoesNotReactivate(EnrollmentStatus.EXPIRED);
    }

    @Test
    void manualConfirmKeepsCancelledEnrollmentInManualReview() {
        assertLateManualConfirmationDoesNotReactivate(EnrollmentStatus.CANCELLED);
    }

    private void assertLateManualConfirmationDoesNotReactivate(EnrollmentStatus enrollmentStatus) {
        CourseEnrollment enrollment = CourseEnrollment.builder()
                .id(44L)
                .enrollmentCode("ENR44")
                .accountId(1L)
                .status(enrollmentStatus)
                .build();
        PaymentTransaction transaction = PaymentTransaction.builder()
                .id(42L)
                .transactionCode("TXN42")
                .enrollment(enrollment)
                .status(PaymentStatus.PENDING)
                .amount(BigDecimal.TEN)
                .build();
        when(transactions.findById(42L)).thenReturn(Optional.of(transaction));
        when(transactions.findByIdWithLock(42L)).thenReturn(Optional.of(transaction));
        when(enrollments.findByIdWithLock(44L)).thenReturn(Optional.of(enrollment));

        var response = paymentService.manualConfirmTransaction(42L, 99L, null);

        assertEquals(PaymentStatus.MANUAL_REVIEW, response.getStatus());
        assertEquals(enrollmentStatus, enrollment.getStatus());
        verify(receipts, never()).save(any());
    }
}
