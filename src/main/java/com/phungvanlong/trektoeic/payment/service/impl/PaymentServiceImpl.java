package com.phungvanlong.trektoeic.payment.service.impl;

import lombok.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.service.EnrollmentService;
import com.phungvanlong.trektoeic.payment.sepay.SepayProperties;
import com.phungvanlong.trektoeic.payment.dto.PaymentResponse;
import com.phungvanlong.trektoeic.payment.payos.PayOSPaymentGateway;
import com.phungvanlong.trektoeic.payment.payos.PayOSProperties;
import com.phungvanlong.trektoeic.payment.sepay.SePayPaymentGateway;
import com.phungvanlong.trektoeic.payment.cash.CashPaymentGateway;
import com.phungvanlong.trektoeic.payment.gateway.PaymentGatewayRegistry;
import com.phungvanlong.trektoeic.payment.gateway.PaymentWebhookGateway;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookRequest;
import com.phungvanlong.trektoeic.payment.dto.PaymentWebhookResult;
import com.phungvanlong.trektoeic.payment.dto.PaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.request.InitSepayPaymentRequest;
import com.phungvanlong.trektoeic.payment.dto.request.SepayWebhookPayload;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentReceiptResponse;
import com.phungvanlong.trektoeic.payment.dto.response.PaymentTransactionResponse;
import com.phungvanlong.trektoeic.payment.dto.response.SepayInitResponse;
import com.phungvanlong.trektoeic.payment.entity.PaymentMethod;
import com.phungvanlong.trektoeic.payment.entity.PaymentReceipt;
import com.phungvanlong.trektoeic.payment.entity.PaymentTransaction;
import com.phungvanlong.trektoeic.payment.entity.PaymentWebhookLog;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.enums.ReconciliationType;
import com.phungvanlong.trektoeic.payment.enums.WebhookProcessStatus;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.payment.mapper.PaymentMapper;
import com.phungvanlong.trektoeic.payment.repository.PaymentMethodRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentReceiptRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionSpecification;
import com.phungvanlong.trektoeic.payment.repository.PaymentWebhookLogRepository;
import com.phungvanlong.trektoeic.payment.service.PaymentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private static final String PAYOS = "PAYOS";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_SUCCESS = "success";

    private final SepayProperties sepayProperties;
    private final PayOSProperties payosProperties;
    private final PaymentTransactionRepository transactionRepository;
    private final PaymentMethodRepository methodRepository;
    private final PaymentWebhookLogRepository webhookLogRepository;
    private final PaymentReceiptRepository receiptRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final EnrollmentService enrollmentService;
    private final CourseClassRepository courseClassRepository;
    private final AccountRepository accountRepository;
    private final PaymentMapper paymentMapper;
    private final ObjectMapper objectMapper;
    private final PaymentGatewayRegistry paymentGatewayRegistry;

    @Override
    @Transactional
    public SepayInitResponse initPayosCheckout(Long currentUserId, InitSepayPaymentRequest request) {
        PayOSPaymentGateway payosGateway = paymentGatewayRegistry.require(PAYOS, PayOSPaymentGateway.class);
        payosGateway.validateCredentials();
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(request.getEnrollmentCode())
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));
        enrollment = lockEnrollment(enrollment);
        validateEnrollmentStatus(enrollment);
        Account account = resolveAccountForEnrollment(currentUserId, enrollment);
        CourseClass courseClass = enrollment.getCourseClass();
        String courseName = courseClass != null && courseClass.getCourse() != null
                ? courseClass.getCourse().getCourseName() : "Khóa học TOEIC";
        String className = courseClass != null ? courseClass.getClassName() : "";

        Optional<PaymentTransaction> active = transactionRepository
                .findFirstByEnrollmentIdAndMethodMethodCodeAndStatusAndExpiresAtAfter(
                        enrollment.getId(), PAYOS, PaymentStatus.PENDING, LocalDateTime.now());
        if (active.isPresent() && active.get().getCheckoutUrl() != null) {
            return paymentMapper.toSepayInitResponse(active.get(), enrollment, courseName, className);
        }
        PaymentMethod method = methodRepository.findByMethodCode(PAYOS)
                .orElseThrow(() -> new IllegalStateException("PAYOS payment method is missing; apply migration V40"));
        if (!method.isActive()) throw new AppException(ErrorCode.VALIDATION_FAILED, "PayOS is currently unavailable");

        long amount;
        try {
            amount = enrollment.getFinalFee().longValueExact();
        } catch (ArithmeticException ex) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "PayOS requires an integer amount in VND");
        }
        long orderCode = System.currentTimeMillis() * 1000L + ThreadLocalRandom.current().nextInt(1000);
        String orderCodeText = Long.toString(orderCode);
        String transactionCode = "TXP" + orderCodeText;
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(payosProperties.getTransactionTimeoutMinutes());
        if (enrollment.getHoldExpiresAt() != null && enrollment.getHoldExpiresAt().isBefore(expiresAt)) {
            expiresAt = enrollment.getHoldExpiresAt();
        }
        PaymentTransaction transaction = PaymentTransaction.builder()
                .transactionCode(transactionCode).gatewayRequestId(orderCodeText)
                .enrollment(enrollment).account(account).method(method).amount(enrollment.getFinalFee())
                .referenceCode(transactionCode).status(PaymentStatus.PENDING)
                .reconciliationType(ReconciliationType.NONE).expiresAt(expiresAt).note(request.getNote()).build();
        transactionRepository.saveAndFlush(transaction);

        long expiresAtEpoch = expiresAt.atZone(ZoneId.systemDefault()).toEpochSecond();
        try {
            PaymentResponse checkoutResult = payosGateway.createPayment(new PaymentRequest(Map.of(
                    "transactionCode", transactionCode,
                    "gatewayRequestId", orderCodeText,
                    "amount", amount,
                    "expiresAtEpoch", expiresAtEpoch)));
            JsonNode root = checkoutResult.providerBody();
            String checkoutUrl = root.path("data").path("checkoutUrl").asText(null);
            String paymentLinkId = root.path("data").path("paymentLinkId").asText(null);
            if (checkoutResult.httpStatus() < 200 || checkoutResult.httpStatus() >= 300 || !"00".equals(root.path("code").asText())
                    || checkoutUrl == null || paymentLinkId == null
                    || root.path("data").path("orderCode").asLong(-1) != orderCode
                    || root.path("data").path("amount").asLong(-1) != amount) {
                markForManualReview(transaction, "PayOS did not return a verifiable checkout link. Check provider status before retrying.");
                return paymentMapper.toSepayInitResponse(transaction, enrollment, courseName, className);
            }
            transaction.setCheckoutUrl(checkoutUrl);
            transaction.setGatewayTransactionId(paymentLinkId);
            transactionRepository.save(transaction);
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            markForManualReview(transaction, "PayOS checkout result is unknown. Reconcile before creating another attempt.");
            return paymentMapper.toSepayInitResponse(transaction, enrollment, courseName, className);
        }
        return paymentMapper.toSepayInitResponse(transaction, enrollment, courseName, className);
    }

    @Override
    @Transactional
    public void processPayosWebhook(JsonNode payload) {
        PayOSPaymentGateway payosGateway = paymentGatewayRegistry.require(PAYOS, PayOSPaymentGateway.class);
        payosGateway.validateCredentials();
        PaymentWebhookResult webhookResult = paymentGatewayRegistry.require(PAYOS, PaymentWebhookGateway.class)
                .verifyWebhook(new PaymentWebhookRequest(null, payload));
        JsonNode data = payload == null ? null : payload.path("data");
        String signature = payload == null ? null : payload.path("signature").asText(null);
        if (data == null || !data.isObject() || signature == null || !webhookResult.signatureValid()) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Invalid PayOS webhook signature");
        }
        long orderCode = data.path("orderCode").asLong(-1);
        String reference = data.path("reference").asText("");
        String idempotencyKey = "PAYOS_" + orderCode + "_" + safeKeyPart(reference.isBlank() ? data.path("paymentLinkId").asText("unknown") : reference);
        if (webhookLogRepository.existsByIdempotencyKey(idempotencyKey)) return;
        PaymentWebhookLog webhook = PaymentWebhookLog.builder().gatewayName(PAYOS).idempotencyKey(idempotencyKey)
                .payloadJson(payload.toString()).processedStatus(WebhookProcessStatus.PROCESSED).build();
        try { webhookLogRepository.saveAndFlush(webhook); }
        catch (DataIntegrityViolationException ex) { return; }

        PaymentTransaction candidate = transactionRepository.findByGatewayRequestId(Long.toString(orderCode)).orElse(null);
        if (candidate == null) {
            markWebhookForReview(webhook, "PayOS orderCode does not match an active transaction");
            return;
        }
        CourseEnrollment lockedEnrollment = candidate.getEnrollment() != null ? lockEnrollment(candidate.getEnrollment()) : null;
        PaymentTransaction transaction = transactionRepository.findByIdWithLock(candidate.getId()).orElse(candidate);
        if (lockedEnrollment != null) transaction.setEnrollment(lockedEnrollment);
        if (transaction.getStatus() == PaymentStatus.CANCELLED) {
            boolean providerConfirmedPayment = "00".equals(data.path("code").asText())
                    && payload.path("success").asBoolean(false);
            if (providerConfirmedPayment) {
                rejectCancelledPaymentCallback(transaction, webhook, "PayOS");
            } else {
                webhook.setProcessedStatus(WebhookProcessStatus.IGNORED);
                webhook.setErrorMessage("Non-success PayOS callback ignored because the transaction is cancelled.");
                webhookLogRepository.save(webhook);
            }
            return;
        }
        if (transaction.getStatus() == PaymentStatus.SUCCESS) return;
        if (!PAYOS.equals(transaction.getMethod().getMethodCode())
                || data.path("amount").asLong(-1) != transaction.getAmount().longValue()
                || !Objects.equals(transaction.getGatewayTransactionId(), data.path("paymentLinkId").asText(null))) {
            markForManualReview(transaction, "PayOS webhook did not match the payment method, amount or payment link.");
            markWebhookForReview(webhook, "PayOS webhook transaction mismatch");
            return;
        }
        if (transaction.getStatus() == PaymentStatus.FAILED) {
            boolean providerConfirmedPayment = "00".equals(data.path("code").asText())
                    && payload.path("success").asBoolean(false);
            if (providerConfirmedPayment) {
                markForManualReview(transaction, "PayOS payment arrived after the transaction expired or failed; review manually.");
                markWebhookForReview(webhook, "PayOS payment arrived after transaction closure");
            } else {
                webhook.setProcessedStatus(WebhookProcessStatus.IGNORED);
                webhook.setErrorMessage("PayOS payment failure received for an already failed transaction.");
                webhookLogRepository.save(webhook);
            }
            return;
        }
        if (!"00".equals(data.path("code").asText()) || !payload.path("success").asBoolean(false)) {
            transaction.setStatus(PaymentStatus.FAILED);
            transaction.setNote("PayOS reported an unsuccessful payment event.");
            transactionRepository.save(transaction);
            return;
        }
        CourseEnrollment enrollment = transaction.getEnrollment();
        if (hasSuccessfulSibling(transaction) || enrollment == null || enrollment.getStatus() != EnrollmentStatus.PENDING_PAYMENT
                || (enrollment.getHoldExpiresAt() != null && !enrollment.getHoldExpiresAt().isAfter(LocalDateTime.now()))) {
            markForManualReview(transaction, "PayOS payment arrived after another settlement or enrollment hold expiry; review manually.");
            markWebhookForReview(webhook, "PayOS payment requires manual review");
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        transaction.setStatus(PaymentStatus.SUCCESS);
        transaction.setPaidAt(now);
        transaction.setReconciliationType(ReconciliationType.AUTO);
        transaction.setReconciledAt(now);
        transaction.setNote("Automatically reconciled from verified PayOS webhook.");
        transactionRepository.save(transaction);
        enrollmentService.confirmPayment(enrollment.getEnrollmentCode());
        createReceiptIfNotExists(transaction, enrollment);
        expireSiblingPendingTransactions(transaction);
    }

    @Override
    @Transactional
    public SepayInitResponse initSepayCheckout(Long currentUserId, InitSepayPaymentRequest request) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(request.getEnrollmentCode())
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));
        enrollment = lockEnrollment(enrollment);

        validateEnrollmentStatus(enrollment);

        Account account = resolveAccountForEnrollment(currentUserId, enrollment);

        CourseClass courseClass = enrollment.getCourseClass();
        String courseName = courseClass != null && courseClass.getCourse() != null ? courseClass.getCourse().getCourseName() : "Khóa học TOEIC";
        String className = courseClass != null ? courseClass.getClassName() : "";

        // Check if an unexpired PENDING transaction already exists for this enrollment (prevents duplicate transaction storm)
        Optional<PaymentTransaction> existingActiveTx = transactionRepository
                .findFirstByEnrollmentIdAndMethodMethodCodeAndStatusAndExpiresAtAfter(
                        enrollment.getId(), sepayProperties.paymentMethodCode(), PaymentStatus.PENDING, LocalDateTime.now());

        if (existingActiveTx.isPresent()) {
            PaymentTransaction activeTx = existingActiveTx.get();
            log.info("Reusing existing active payment transaction: {} for enrollment: {}",
                    activeTx.getTransactionCode(), enrollment.getEnrollmentCode());
            return paymentMapper.toSepayInitResponse(activeTx, enrollment, courseName, className);
        }

        PaymentMethod method = getOrCreateSepayPaymentMethod();

        String transactionCode = "TXN" + System.currentTimeMillis();
        String referenceCode = sepayProperties.getOrderPrefix() + enrollment.getEnrollmentCode() + "_" + (System.currentTimeMillis() % 100000);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(sepayProperties.getTransactionTimeoutMinutes());
        if (enrollment.getHoldExpiresAt() != null && enrollment.getHoldExpiresAt().isBefore(expiresAt)) {
            expiresAt = enrollment.getHoldExpiresAt();
        }

        String paymentMethod = (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank())
                ? request.getPaymentMethod().trim()
                : "BANK_TRANSFER";

        SePayPaymentGateway sepayGateway = paymentGatewayRegistry.require(
                sepayProperties.paymentMethodCode(), SePayPaymentGateway.class);
        PaymentResponse gatewayResponse = sepayGateway.createPayment(new PaymentRequest(Map.of(
                "referenceCode", referenceCode,
                "transactionCode", transactionCode,
                "amount", enrollment.getFinalFee(),
                "paymentMethod", paymentMethod)));
        String checkoutUrl = gatewayResponse.checkoutUrl();

        PaymentTransaction transaction = PaymentTransaction.builder()
                .transactionCode(transactionCode)
                .enrollment(enrollment)
                .account(account)
                .method(method)
                .amount(enrollment.getFinalFee())
                .referenceCode(referenceCode)
                .status(PaymentStatus.PENDING)
                .reconciliationType(ReconciliationType.NONE)
                .checkoutUrl(checkoutUrl)
                .expiresAt(expiresAt)
                .note(request.getNote())
                .build();

        PaymentTransaction saved = transactionRepository.save(transaction);
        log.info("Initialized SePay Sandbox payment transaction: {} for enrollment: {}", transactionCode, enrollment.getEnrollmentCode());

        return paymentMapper.toSepayInitResponse(saved, enrollment, courseName, className);
    }

    private String safeKeyPart(String value) {
        if (value == null || value.isBlank()) return "unknown";
        return value.replaceAll("[^A-Za-z0-9_-]", "_");
    }

    private void markWebhookForReview(PaymentWebhookLog webhookLog, String message) {
        webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
        webhookLog.setErrorMessage(message);
        webhookLogRepository.save(webhookLog);
    }

    @Override
    @Transactional
    public SepayInitResponse initCashCheckout(Long currentUserId, InitSepayPaymentRequest request) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(request.getEnrollmentCode())
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));
        enrollment = lockEnrollment(enrollment);

        validateEnrollmentStatus(enrollment);

        Account account = resolveAccountForEnrollment(currentUserId, enrollment);

        CourseClass courseClass = enrollment.getCourseClass();
        String courseName = courseClass != null && courseClass.getCourse() != null ? courseClass.getCourse().getCourseName() : "Khóa học TOEIC";
        String className = courseClass != null ? courseClass.getClassName() : "";

        Optional<PaymentTransaction> existingActiveTx = transactionRepository
                .findFirstByEnrollmentIdAndStatusAndExpiresAtAfter(enrollment.getId(), PaymentStatus.PENDING, LocalDateTime.now());

        if (existingActiveTx.isPresent()) {
            PaymentTransaction activeTx = existingActiveTx.get();
            log.info("Reusing existing active payment transaction: {} for enrollment: {}",
                    activeTx.getTransactionCode(), enrollment.getEnrollmentCode());
            return paymentMapper.toSepayInitResponse(activeTx, enrollment, courseName, className);
        }

        CashPaymentGateway cashGateway = paymentGatewayRegistry.require("CASH", CashPaymentGateway.class);
        PaymentMethod method = cashGateway.getOrCreatePaymentMethod();
        String transactionCode = "TXN_CASH_" + System.currentTimeMillis();
        String referenceCode = "TM_" + enrollment.getEnrollmentCode();
        LocalDateTime expiresAt = enrollment.getHoldExpiresAt() != null
                ? enrollment.getHoldExpiresAt()
                : LocalDateTime.now().plusHours(24);

        PaymentTransaction transaction = PaymentTransaction.builder()
                .transactionCode(transactionCode)
                .enrollment(enrollment)
                .account(account)
                .method(method)
                .amount(enrollment.getFinalFee())
                .referenceCode(referenceCode)
                .status(PaymentStatus.PENDING)
                .reconciliationType(ReconciliationType.PENDING_MANUAL)
                .expiresAt(expiresAt)
                .note(request.getNote() != null && !request.getNote().isBlank() ? request.getNote().trim() : "Chờ học viên nộp tiền mặt tại quầy trung tâm")
                .build();

        PaymentTransaction saved = transactionRepository.save(transaction);
        log.info("Initialized Cash payment transaction: {} for enrollment: {}", transactionCode, enrollment.getEnrollmentCode());

        return paymentMapper.toSepayInitResponse(saved, enrollment, courseName, className);
    }

    private void validateEnrollmentStatus(CourseEnrollment enrollment) {
        if (enrollment.getStatus() == EnrollmentStatus.PAID) {
            throw new AppException(ErrorCode.ENROLLMENT_ALREADY_CONFIRMED);
        }
        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED || enrollment.getStatus() == EnrollmentStatus.EXPIRED) {
            throw new AppException(ErrorCode.ENROLLMENT_CANNOT_BE_CONFIRMED);
        }
        if (enrollment.getHoldExpiresAt() != null && !enrollment.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            throw new AppException(ErrorCode.ENROLLMENT_CANNOT_BE_CONFIRMED);
        }
    }

    private CourseEnrollment lockEnrollment(CourseEnrollment enrollment) {
        if (enrollment.getId() == null) {
            return enrollment;
        }
        return enrollmentRepository.findByIdWithLock(enrollment.getId()).orElse(enrollment);
    }

    private Account resolveAccountForEnrollment(Long currentUserId, CourseEnrollment enrollment) {
        Account account = null;
        if (currentUserId != null) {
            account = accountRepository.findById(currentUserId).orElse(null);
        }
        if (account == null && enrollment.getAccountId() != null) {
            account = accountRepository.findById(enrollment.getAccountId()).orElse(null);
        }
        if (account == null) {
            throw new AppException(ErrorCode.USER_NOT_FOUND);
        }
        return account;
    }

    private PaymentMethod getOrCreateSepayPaymentMethod() {
        String methodCode = sepayProperties.paymentMethodCode();
        return methodRepository.findByMethodCode(methodCode)
                .orElseGet(() -> methodRepository.save(PaymentMethod.builder()
                        .methodCode(methodCode)
                        .methodName("Cổng thanh toán SePay Sandbox")
                        .isActive(true)
                        .build()));
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentTransactionResponse getTransactionByCode(String transactionCode) {
        PaymentTransaction transaction = transactionRepository.findByTransactionCode(transactionCode)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        assertStudentOrAdminAccess(transaction.getAccount() != null ? transaction.getAccount().getId()
                : transaction.getEnrollment() != null ? transaction.getEnrollment().getAccountId() : null);
        return mapToStudentTransactionResponse(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentTransactionResponse getTransactionByEnrollmentCode(String enrollmentCode) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrollmentCode)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));
        assertStudentOrAdminAccess(enrollment.getAccountId());

        PaymentTransaction transaction = transactionRepository.findTopByEnrollmentIdOrderByCreatedAtDesc(enrollment.getId())
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));

        return mapToStudentTransactionResponse(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentReceiptResponse getReceiptByTransactionCode(String transactionCode) {
        PaymentReceipt receipt = receiptRepository.findByTransactionTransactionCode(transactionCode)
                .orElseThrow(() -> new AppException(ErrorCode.RECEIPT_NOT_FOUND));
        PaymentTransaction transaction = receipt.getTransaction();
        assertStudentOrAdminAccess(transaction != null && transaction.getAccount() != null
                ? transaction.getAccount().getId()
                : transaction != null && transaction.getEnrollment() != null
                ? transaction.getEnrollment().getAccountId() : null);

        return mapToReceiptResponse(receipt);
    }

    @Override
    @Transactional
    public Map<String, Object> processSepayPaymentGatewayIpn(String secretHeader, JsonNode payload) {
        validateSepayIpnSecret(secretHeader);
        if (payload == null || !payload.path("order").isObject() || !payload.path("transaction").isObject()) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Invalid SePay Payment Gateway IPN payload");
        }

        JsonNode order = payload.path("order");
        JsonNode providerTransaction = payload.path("transaction");
        String notificationType = payload.path("notification_type").asText("");
        String providerEventId = providerTransaction.path("id").asText(order.path("id").asText(""));
        if (providerEventId.isBlank()) providerEventId = payload.path("timestamp").asText("unknown");
        String methodCode = sepayProperties.paymentMethodCode();
        String idempotencyKey = "SEPAY_" + methodCode + "_" + safeKeyPart(providerEventId);

        if (webhookLogRepository.existsByIdempotencyKey(idempotencyKey)) {
            return webhookResponse(true, "Ignored duplicate SePay IPN");
        }

        PaymentWebhookLog webhookLog = PaymentWebhookLog.builder()
                .gatewayName(methodCode)
                .idempotencyKey(idempotencyKey)
                .payloadJson(payload.toString())
                .processedStatus(WebhookProcessStatus.PROCESSED)
                .build();
        try {
            webhookLogRepository.saveAndFlush(webhookLog);
        } catch (DataIntegrityViolationException ex) {
            return webhookResponse(true, "Ignored duplicate SePay IPN");
        }

        try {
            if (!"ORDER_PAID".equalsIgnoreCase(notificationType)) {
                webhookLog.setProcessedStatus(WebhookProcessStatus.IGNORED);
                webhookLog.setErrorMessage("Ignored SePay notification type: " + notificationType);
                webhookLogRepository.save(webhookLog);
                return webhookResponse(true, "Notification acknowledged");
            }

            String invoiceNumber = order.path("order_invoice_number").asText("").trim();
            BigDecimal paidAmount = parseIpnAmount(providerTransaction.path("transaction_amount"));
            String orderStatus = order.path("order_status").asText("");
            String transactionStatus = providerTransaction.path("transaction_status").asText("");
            if (!"CAPTURED".equalsIgnoreCase(orderStatus) || !"APPROVED".equalsIgnoreCase(transactionStatus)) {
                webhookLog.setProcessedStatus(WebhookProcessStatus.IGNORED);
                webhookLog.setErrorMessage("SePay order/transaction is not captured and approved");
                webhookLogRepository.save(webhookLog);
                return webhookResponse(true, "Non-final payment notification acknowledged");
            }

            PaymentTransaction candidate = findTransactionByOrderCode(invoiceNumber);
            if (candidate == null) {
                webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
                webhookLog.setErrorMessage("No transaction matches SePay invoice " + invoiceNumber);
                webhookLogRepository.save(webhookLog);
                return webhookResponse(true, "Payment notification acknowledged for manual reconciliation");
            }

            CourseEnrollment candidateEnrollment = candidate.getEnrollment();
            CourseEnrollment lockedEnrollment = candidateEnrollment != null ? lockEnrollment(candidateEnrollment) : null;
            PaymentTransaction transaction = transactionRepository.findByIdWithLock(candidate.getId()).orElse(candidate);
            if (lockedEnrollment != null) transaction.setEnrollment(lockedEnrollment);
            if (rejectCancelledPaymentCallback(transaction, webhookLog, "SePay")) {
                return webhookResponse(true, "Payment notification acknowledged for a cancelled transaction");
            }
            if (transaction.getStatus() == PaymentStatus.SUCCESS) {
                return webhookResponse(true, "Transaction already confirmed");
            }

            BigDecimal orderAmount = parseIpnAmount(order.path("order_amount"));
            boolean validCurrency = "VND".equalsIgnoreCase(order.path("order_currency").asText())
                    && "VND".equalsIgnoreCase(providerTransaction.path("transaction_currency").asText());
            if (!SepayProperties.PRODUCTION_METHOD_CODE.equals(transaction.getMethod().getMethodCode())
                    || !validCurrency || paidAmount == null || orderAmount == null
                    || paidAmount.compareTo(orderAmount) != 0) {
                markForManualReview(transaction, "SePay IPN method, currency or amount mismatch.");
                webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
                webhookLog.setErrorMessage("SePay IPN method, currency or amount mismatch");
                webhookLogRepository.save(webhookLog);
                return webhookResponse(true, "Payment notification acknowledged for manual reconciliation");
            }

            if (hasSuccessfulSibling(transaction)) {
                markForManualReview(transaction, "Another payment attempt for this enrollment was already settled.");
                webhookLog.setErrorMessage("Another transaction already settled for enrollment");
                webhookLogRepository.save(webhookLog);
                return webhookResponse(true, "Duplicate payment acknowledged for manual reconciliation");
            }

            if (paidAmount.compareTo(transaction.getAmount()) < 0) {
                handleInsufficientPayment(transaction, paidAmount);
            } else if (paidAmount.compareTo(transaction.getAmount()) > 0) {
                markForManualReview(transaction, "SePay payment amount exceeds the enrollment amount; reconcile manually.");
            } else {
                Map<String, Object> lateResult = handleLatePaymentIfApplicable(transaction, webhookLog);
                if (lateResult != null) return lateResult;
                SepayWebhookPayload normalizedPayload = SepayWebhookPayload.builder()
                        .referenceCode(providerTransaction.path("transaction_id").asText(providerTransactionId(providerTransaction)))
                        .transactionDate(providerTransaction.path("transaction_date").asText(null))
                        .transferAmount(paidAmount)
                        .orderCode(invoiceNumber)
                        .amount(paidAmount)
                        .transferType("in")
                        .status("success")
                        .build();
                handlePaymentSuccess(transaction, normalizedPayload);
                expireSiblingPendingTransactions(transaction);
            }

            webhookLogRepository.save(webhookLog);
            return webhookResponse(true, "SePay Payment Gateway IPN processed");
        } catch (Exception ex) {
            log.error("Error processing SePay Payment Gateway IPN", ex);
            webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
            webhookLog.setErrorMessage(ex.getMessage());
            webhookLogRepository.save(webhookLog);
            return webhookResponse(false, "IPN received; reconciliation requires review");
        }
    }

    private void validateSepayIpnSecret(String suppliedSecret) {
        String expectedSecret = sepayProperties.getIpnSecretKey();
        if (expectedSecret == null || expectedSecret.isBlank() || suppliedSecret == null
                || !MessageDigest.isEqual(expectedSecret.trim().getBytes(StandardCharsets.UTF_8),
                        suppliedSecret.trim().getBytes(StandardCharsets.UTF_8))) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Invalid SePay IPN secret");
        }
    }

    private BigDecimal parseIpnAmount(JsonNode value) {
        if (value == null || value.isNull() || value.asText().isBlank()) return null;
        try {
            return new BigDecimal(value.asText());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String providerTransactionId(JsonNode transaction) {
        String transactionId = transaction.path("transaction_id").asText("");
        return transactionId.isBlank() ? transaction.path("id").asText("") : transactionId;
    }

    @Override
    @Transactional
    public Map<String, Object> processSepayWebhook(String authHeader, SepayWebhookPayload payload, String rawPayload) {
        String methodCode = sepayProperties.paymentMethodCode();
        paymentGatewayRegistry.require(methodCode, PaymentWebhookGateway.class)
                .verifyWebhook(new PaymentWebhookRequest(authHeader, objectMapper.valueToTree(payload)));

        String webhookId = payload.getId() != null ? String.valueOf(payload.getId())
                : (payload.getReferenceCode() != null ? payload.getReferenceCode() : UUID.randomUUID().toString());
        String idempotencyKey = SepayProperties.SANDBOX_METHOD_CODE.equals(methodCode)
                ? "SEPAY_" + webhookId
                : "SEPAY_" + methodCode + "_" + webhookId;

        // Check Idempotency
        if (webhookLogRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.warn("SePay webhook duplicate detected for key: {}. Skipping processing.", idempotencyKey);
            return webhookResponse(true, "Ignored duplicate webhook");
        }

        PaymentWebhookLog webhookLog = PaymentWebhookLog.builder()
                .gatewayName(methodCode)
                .idempotencyKey(idempotencyKey)
                .payloadJson(rawPayload != null ? rawPayload : "")
                .processedStatus(WebhookProcessStatus.PROCESSED)
                .build();

        try {
            webhookLogRepository.saveAndFlush(webhookLog);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Concurrent duplicate webhook caught by unique constraint on idempotency key: {}", idempotencyKey);
            return webhookResponse(true, "Ignored duplicate concurrent webhook");
        }

        try {
            // Find target transaction candidate
            PaymentTransaction candidate = findTransactionFromPayload(payload);
            if (candidate == null) {
                log.warn("SePay webhook: No matching transaction found for payload: {}", payload);
                webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
                webhookLog.setErrorMessage("No matching transaction found in database");
                webhookLogRepository.save(webhookLog);
                return webhookResponse(false, "Transaction not found");
            }

            CourseEnrollment candidateEnrollment = candidate.getEnrollment();
            CourseEnrollment lockedEnrollment = candidateEnrollment != null
                    ? lockEnrollment(candidateEnrollment)
                    : null;

            // Acquire Pessimistic Write Lock on PaymentTransaction
            PaymentTransaction transaction = transactionRepository.findByIdWithLock(candidate.getId())
                    .orElse(candidate);
            if (lockedEnrollment != null) {
                transaction.setEnrollment(lockedEnrollment);
            }

            if (rejectCancelledPaymentCallback(transaction, webhookLog, "SePay")) {
                return webhookResponse(true, "Payment notification acknowledged for a cancelled transaction");
            }

            // Idempotency check inside the critical section
            if (transaction.getStatus() == PaymentStatus.SUCCESS) {
                log.info("Transaction {} already confirmed as SUCCESS. Skipping duplicate processing.", transaction.getTransactionCode());
                return webhookResponse(true, "Transaction already confirmed");
            }

            if (hasSuccessfulSibling(transaction)) {
                markForManualReview(transaction,
                        "Thanh toán khác của lượt ghi danh này đã được xác nhận trước đó.");
                webhookLog.setProcessedStatus(WebhookProcessStatus.PROCESSED);
                webhookLog.setErrorMessage("Another transaction already settled for enrollment");
                webhookLogRepository.save(webhookLog);
                return webhookResponse(true, "Already settled; duplicate payment sent to manual review");
            }

            BigDecimal transferAmount = payload.getTransferAmount() != null
                    ? payload.getTransferAmount()
                    : (payload.getAmount() != null ? payload.getAmount() : BigDecimal.ZERO);

            if (transaction.getStatus() == PaymentStatus.FAILED) {
                if (transferAmount.signum() > 0) {
                    markForManualReview(transaction,
                            "SePay payment arrived after the transaction expired or failed; review manually.");
                    webhookLog.setProcessedStatus(WebhookProcessStatus.PROCESSED);
                    webhookLog.setErrorMessage("Payment arrived after transaction closure and requires manual review.");
                    webhookLogRepository.save(webhookLog);
                    return webhookResponse(true, "Late payment recorded for manual review");
                }
                webhookLog.setProcessedStatus(WebhookProcessStatus.IGNORED);
                webhookLog.setErrorMessage("No payment amount was received for an already failed transaction.");
                webhookLogRepository.save(webhookLog);
                return webhookResponse(true, "Failed transaction acknowledged");
            }

            if (transferAmount.compareTo(transaction.getAmount()) < 0) {
                handleInsufficientPayment(transaction, transferAmount);
            } else {
                Map<String, Object> lateResult = handleLatePaymentIfApplicable(transaction, webhookLog);
                if (lateResult != null) {
                    return lateResult;
                }
                handlePaymentSuccess(transaction, payload);
            }

            webhookLogRepository.save(webhookLog);
            if (transaction.getStatus() == PaymentStatus.SUCCESS) {
                expireSiblingPendingTransactions(transaction);
            }
            return webhookResponse(true, "Webhook processed successfully");

        } catch (Exception ex) {
            log.error("Error processing SePay webhook: ", ex);
            webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
            webhookLog.setErrorMessage(ex.getMessage());
            webhookLogRepository.save(webhookLog);
            return Map.of(KEY_SUCCESS, false, "error", ex.getMessage() != null ? ex.getMessage() : "Internal error");
        }
    }

    private Map<String, Object> webhookResponse(boolean success, String message) {
        return Map.of(KEY_SUCCESS, success, KEY_MESSAGE, message);
    }

    private void handleInsufficientPayment(PaymentTransaction transaction, BigDecimal transferAmount) {
        transaction.setStatus(PaymentStatus.MANUAL_REVIEW);
        transaction.setReconciliationType(ReconciliationType.NEEDS_REVIEW);
        transaction.setNote("Thiếu tiền: Đã chuyển " + transferAmount + " VNĐ / Cần đóng " + transaction.getAmount() + " VNĐ");
        transactionRepository.save(transaction);
        log.warn("SePay Webhook: Insufficient payment amount for transaction: {}", transaction.getTransactionCode());
    }

    private Map<String, Object> handleLatePaymentIfApplicable(PaymentTransaction transaction, PaymentWebhookLog webhookLog) {
        CourseEnrollment enrollment = transaction.getEnrollment();
        if (enrollment == null) {
            return null;
        }
        if (enrollment.getStatus() == EnrollmentStatus.EXPIRED || enrollment.getStatus() == EnrollmentStatus.CANCELLED
                || enrollment.getStatus() == EnrollmentStatus.PAID
                || (enrollment.getStatus() == EnrollmentStatus.PENDING_PAYMENT
                && enrollment.getHoldExpiresAt() != null
                && !enrollment.getHoldExpiresAt().isAfter(LocalDateTime.now()))) {
            markForManualReview(transaction,
                    "Tiền nhận sau khi lượt giữ chỗ đã hết hạn hoặc bị hủy; cần đối soát hoàn tiền/chuyển lớp.");
            webhookLog.setProcessedStatus(WebhookProcessStatus.PROCESSED);
            webhookLog.setErrorMessage("Payment arrived after enrollment expiry/cancellation");
            webhookLogRepository.save(webhookLog);
            return webhookResponse(true, "Payment arrived after reservation expiry; sent to manual review");
        }
        return null;
    }

    private void markForManualReview(PaymentTransaction transaction, String note) {
        transaction.setStatus(PaymentStatus.MANUAL_REVIEW);
        transaction.setReconciliationType(ReconciliationType.NEEDS_REVIEW);
        transaction.setNote(note);
        transactionRepository.save(transaction);
    }

    private boolean hasSuccessfulSibling(PaymentTransaction transaction) {
        return transaction.getEnrollment() != null && transactionRepository.findByEnrollmentId(transaction.getEnrollment().getId())
                .stream().anyMatch(sibling -> !Objects.equals(sibling.getId(), transaction.getId())
                        && sibling.getStatus() == PaymentStatus.SUCCESS);
    }

    private void expireSiblingPendingTransactions(PaymentTransaction settled) {
        if (settled.getEnrollment() == null) return;
        List<PaymentTransaction> siblings = transactionRepository.findByEnrollmentId(settled.getEnrollment().getId());
        for (PaymentTransaction sibling : siblings) {
            if (!Objects.equals(sibling.getId(), settled.getId()) && sibling.getStatus() == PaymentStatus.PENDING) {
                sibling.setStatus(PaymentStatus.EXPIRED);
                sibling.setNote("Expired because another payment for this enrollment was settled.");
                transactionRepository.save(sibling);
            }
        }
    }

    private void handlePaymentSuccess(PaymentTransaction transaction, SepayWebhookPayload payload) {
        transaction.setStatus(PaymentStatus.SUCCESS);
        transaction.setGatewayTransactionId(payload.getReferenceCode() != null ? payload.getReferenceCode() : String.valueOf(payload.getId()));
        transaction.setPaidAt(LocalDateTime.now());
        transaction.setReconciliationType(ReconciliationType.AUTO);
        transaction.setReconciledAt(LocalDateTime.now());
        transaction.setNote(payload.getTransactionDate() != null ? "Tự động đối soát qua SePay Webhook (" + payload.getTransactionDate() + ")" : "Tự động đối soát qua SePay Webhook");
        transactionRepository.save(transaction);
        CourseEnrollment enrollment = transaction.getEnrollment();
        if (enrollment != null) {
            enrollmentService.confirmPayment(enrollment.getEnrollmentCode());
        }
        createReceiptIfNotExists(transaction, transaction.getEnrollment());
        log.info("SePay Webhook successfully processed for transaction: {}, enrollment: {}",
                transaction.getTransactionCode(), transaction.getEnrollment() != null ? transaction.getEnrollment().getEnrollmentCode() : "N/A");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentTransactionResponse> getMyPaymentHistory(Long currentUserId, Pageable pageable) {
        Page<PaymentTransaction> page = transactionRepository.findByAccountIdOrderByCreatedAtDesc(currentUserId, pageable);
        List<PaymentTransactionResponse> items = page.getContent().stream()
                .map(this::mapToStudentTransactionResponse)
                .collect(Collectors.toList());

        return PageResponse.<PaymentTransactionResponse>builder()
                .content(items)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentTransactionResponse> getAllTransactionsForAdmin(
            PaymentStatus status,
            String methodCode,
            String reconciliationType,
            Pageable pageable) {
        ReconciliationType recType = null;
        if (reconciliationType != null && !reconciliationType.isBlank() && !"ALL".equalsIgnoreCase(reconciliationType)) {
            try {
                recType = ReconciliationType.valueOf(reconciliationType.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {}
        }

        Specification<PaymentTransaction> spec = PaymentTransactionSpecification.filter(status, methodCode, recType);
        Page<PaymentTransaction> page = transactionRepository.findAll(spec, pageable);

        List<PaymentTransactionResponse> items = page.getContent().stream()
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());

        return PageResponse.<PaymentTransactionResponse>builder()
                .content(items)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getAdminPaymentStats() {
        BigDecimal totalRevenue = transactionRepository.sumSuccessfulPaymentAmount();
        long successCount = transactionRepository.countByStatus(PaymentStatus.SUCCESS);
        long pendingCount = transactionRepository.countByStatus(PaymentStatus.PENDING);
        long reviewCount = transactionRepository.countByStatus(PaymentStatus.MANUAL_REVIEW);
        long failedCount = transactionRepository.countByStatus(PaymentStatus.FAILED);

        long autoReconciledCount = transactionRepository.countByReconciliationTypeAndStatus(ReconciliationType.AUTO, PaymentStatus.SUCCESS);
        BigDecimal autoReconciledRevenue = transactionRepository.sumAmountByReconciliationTypeAndStatus(ReconciliationType.AUTO, PaymentStatus.SUCCESS);
        long pendingCashCount = transactionRepository.countByReconciliationTypeAndStatus(ReconciliationType.PENDING_MANUAL, PaymentStatus.PENDING);
        BigDecimal pendingCashAmount = transactionRepository.sumAmountByReconciliationTypeAndStatus(ReconciliationType.PENDING_MANUAL, PaymentStatus.PENDING);
        long manualReconciledCount = transactionRepository.countByReconciliationTypeAndStatus(ReconciliationType.MANUAL, PaymentStatus.SUCCESS);
        BigDecimal manualReconciledRevenue = transactionRepository.sumAmountByReconciliationTypeAndStatus(ReconciliationType.MANUAL, PaymentStatus.SUCCESS);

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        stats.put("paidEnrollmentWithoutTransaction", enrollmentRepository.sumPaidEnrollmentWithoutSuccessfulTransaction());
        stats.put("paidEnrollmentWithoutTransactionCount", enrollmentRepository.countPaidEnrollmentsWithoutSuccessfulTransaction());
        stats.put("successCount", successCount);
        stats.put("pendingCount", pendingCount);
        stats.put("reviewCount", reviewCount);
        stats.put("failedCount", failedCount);
        stats.put("autoReconciledCount", autoReconciledCount);
        stats.put("autoReconciledRevenue", autoReconciledRevenue != null ? autoReconciledRevenue : BigDecimal.ZERO);
        stats.put("pendingCashCount", pendingCashCount);
        stats.put("pendingCashAmount", pendingCashAmount != null ? pendingCashAmount : BigDecimal.ZERO);
        stats.put("manualReconciledCount", manualReconciledCount);
        stats.put("manualReconciledRevenue", manualReconciledRevenue != null ? manualReconciledRevenue : BigDecimal.ZERO);
        stats.put("monthlyRevenue", getMonthlyRevenue());
        stats.put("dailyRevenue", getDailyRevenue());
        return stats;
    }

    private List<Map<String, Object>> getDailyRevenue() {
        LocalDate firstDay = LocalDate.now().minusDays(29);
        Map<String, BigDecimal> revenueByDay = new HashMap<>();
        for (Object[] row : transactionRepository.sumSuccessfulRevenueByDaySince(firstDay.atStartOfDay())) {
            BigDecimal revenue = row[1] instanceof BigDecimal amount
                    ? amount
                    : new BigDecimal(String.valueOf(row[1]));
            revenueByDay.put(String.valueOf(row[0]), revenue);
        }

        List<Map<String, Object>> dailyRevenue = new ArrayList<>(30);
        for (int offset = 0; offset < 30; offset++) {
            String day = firstDay.plusDays(offset).toString();
            dailyRevenue.add(Map.of("day", day, "revenue", revenueByDay.getOrDefault(day, BigDecimal.ZERO)));
        }
        return dailyRevenue;
    }

    private List<Map<String, Object>> getMonthlyRevenue() {
        YearMonth currentMonth = YearMonth.now();
        YearMonth firstMonth = currentMonth.minusMonths(11);
        LocalDateTime start = firstMonth.atDay(1).atStartOfDay();
        Map<String, BigDecimal> revenueByMonth = new HashMap<>();

        for (Object[] row : transactionRepository.sumSuccessfulRevenueByMonthSince(start)) {
            String month = String.valueOf(row[0]);
            BigDecimal revenue = row[1] instanceof BigDecimal amount
                    ? amount
                    : new BigDecimal(String.valueOf(row[1]));
            revenueByMonth.put(month, revenue);
        }

        List<Map<String, Object>> monthlyRevenue = new ArrayList<>(12);
        for (int offset = 0; offset < 12; offset++) {
            YearMonth month = firstMonth.plusMonths(offset);
            monthlyRevenue.add(Map.of(
                    "month", month.toString(),
                    "revenue", revenueByMonth.getOrDefault(month.toString(), BigDecimal.ZERO)));
        }
        return monthlyRevenue;
    }

    @Override
    @Transactional
    public PaymentTransactionResponse manualConfirmTransaction(Long transactionId, Long adminId, String note) {
        PaymentTransaction candidate = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        CourseEnrollment lockedEnrollment = candidate.getEnrollment() != null
                ? lockEnrollment(candidate.getEnrollment())
                : null;
        PaymentTransaction transaction = transactionRepository.findByIdWithLock(transactionId)
                .orElse(candidate);
        if (lockedEnrollment != null) {
            transaction.setEnrollment(lockedEnrollment);
        }

        if (transaction.getStatus() == PaymentStatus.MANUAL_REVIEW && (note == null || note.isBlank())) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "Manual review transactions require an audit note before settlement.");
        }

        if (transaction.getStatus() == PaymentStatus.SUCCESS) {
            if (transaction.getReconciliationType() == null
                    || transaction.getReconciliationType() == ReconciliationType.NONE) {
                Account adminAccount = adminId != null ? accountRepository.findById(adminId).orElse(null) : null;
                transaction.setReconciliationType(ReconciliationType.MANUAL);
                transaction.setReconciledBy(adminAccount);
                transaction.setReconciledAt(LocalDateTime.now());
                if (note != null && !note.isBlank()) {
                    transaction.setNote(note.trim());
                }
                transactionRepository.save(transaction);
            }
            return mapToTransactionResponse(transaction);
        }

        if (transaction.getStatus() != PaymentStatus.PENDING && transaction.getStatus() != PaymentStatus.MANUAL_REVIEW) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, "Chỉ có thể đối soát giao dịch đang chờ xác nhận.");
        }

        if (hasSuccessfulSibling(transaction)) {
            markForManualReview(transaction, "Giao dịch khác của lượt ghi danh này đã được xác nhận trước đó.");
            return mapToTransactionResponse(transaction);
        }

        if (lockedEnrollment != null && (lockedEnrollment.getStatus() != EnrollmentStatus.PENDING_PAYMENT
                || (lockedEnrollment.getHoldExpiresAt() != null
                && !lockedEnrollment.getHoldExpiresAt().isAfter(LocalDateTime.now())))) {
            markForManualReview(transaction,
                    "Tiền mặt được xác nhận sau khi lượt giữ chỗ hết hạn hoặc bị hủy; cần đối soát hoàn tiền/chuyển lớp.");
            return mapToTransactionResponse(transaction);
        }

        Account adminAccount = adminId != null ? accountRepository.findById(adminId).orElse(null) : null;
        transaction.setStatus(PaymentStatus.SUCCESS);
        transaction.setPaidAt(LocalDateTime.now());
        transaction.setReconciliationType(ReconciliationType.MANUAL);
        transaction.setReconciledBy(adminAccount);
        transaction.setReconciledAt(LocalDateTime.now());
        if (note != null && !note.isBlank()) {
            transaction.setNote(note.trim());
        } else if (transaction.getMethod() != null && "CASH".equals(transaction.getMethod().getMethodCode())) {
            transaction.setNote("Admin đã đối soát và thu đủ tiền mặt tại quầy");
        }
        PaymentTransaction saved = transactionRepository.save(transaction);

        CourseEnrollment enrollment = saved.getEnrollment();
        if (enrollment != null) {
            enrollmentService.confirmPayment(enrollment.getEnrollmentCode());
            createReceiptIfNotExists(saved, enrollment);
        }
        expireSiblingPendingTransactions(saved);
        log.info("Admin {} manually confirmed payment transaction: {}", adminId, saved.getTransactionCode());

        return mapToTransactionResponse(saved);
    }

    @Override
    @Transactional
    public PaymentTransactionResponse adjustReconciliationStatus(
            Long transactionId,
            Long adminId,
            ReconciliationType reconciliationType,
            String note) {
        if (reconciliationType == null || reconciliationType == ReconciliationType.AUTO) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "Automatic reconciliation status can only be assigned by a verified provider callback.");
        }
        if (note == null || note.isBlank() || note.trim().length() > 500) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "An adjustment reason between 1 and 500 characters is required.");
        }

        PaymentTransaction candidate = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        CourseEnrollment lockedEnrollment = candidate.getEnrollment() != null
                ? lockEnrollment(candidate.getEnrollment())
                : null;
        PaymentTransaction transaction = transactionRepository.findByIdWithLock(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        if (lockedEnrollment != null) transaction.setEnrollment(lockedEnrollment);

        if (reconciliationType == ReconciliationType.PENDING_MANUAL
                && (transaction.getStatus() != PaymentStatus.PENDING
                || transaction.getMethod() == null
                || !"CASH".equals(transaction.getMethod().getMethodCode()))) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "Pending manual reconciliation is only valid for pending cash transactions.");
        }

        ReconciliationType previousType = transaction.getReconciliationType();
        if (previousType == reconciliationType) return mapToTransactionResponse(transaction);

        Account adminAccount = adminId != null ? accountRepository.findById(adminId).orElse(null) : null;
        transaction.setReconciliationType(reconciliationType);
        if (reconciliationType == ReconciliationType.MANUAL) {
            transaction.setReconciledBy(adminAccount);
            transaction.setReconciledAt(LocalDateTime.now());
        } else {
            transaction.setReconciledBy(null);
            transaction.setReconciledAt(null);
        }

        String auditEntry = "Reconciliation adjusted by admin #" + adminId + " from " + previousType
                + " to " + reconciliationType + ": " + note.trim();
        String previousNote = transaction.getNote();
        transaction.setNote(previousNote == null || previousNote.isBlank()
                ? auditEntry
                : previousNote + " | " + auditEntry);

        return mapToTransactionResponse(transactionRepository.save(transaction));
    }

    @Override
    @Transactional
    public PaymentTransactionResponse cancelCashTransactionNotReceived(Long transactionId, Long adminId) {
        PaymentTransaction candidate = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        CourseEnrollment lockedEnrollment = candidate.getEnrollment() != null
                ? lockEnrollment(candidate.getEnrollment())
                : null;
        PaymentTransaction transaction = transactionRepository.findByIdWithLock(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));

        if (transaction.getMethod() == null || !"CASH".equals(transaction.getMethod().getMethodCode())
                || transaction.getStatus() != PaymentStatus.PENDING
                || transaction.getReconciliationType() != ReconciliationType.PENDING_MANUAL) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "Only pending cash transactions can be cancelled as unpaid.");
        }
        if (lockedEnrollment == null || lockedEnrollment.getStatus() != EnrollmentStatus.PENDING_PAYMENT) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "The enrollment is no longer waiting for payment.");
        }

        transaction.setEnrollment(lockedEnrollment);
        transaction.setStatus(PaymentStatus.CANCELLED);
        transaction.setReconciliationType(ReconciliationType.NONE);
        String reason = "Admin #" + adminId + " hủy đơn vì trung tâm chưa nhận được tiền mặt.";
        String previousNote = transaction.getNote();
        transaction.setNote(previousNote == null || previousNote.isBlank()
                ? reason
                : previousNote + " | " + reason);
        PaymentTransaction saved = transactionRepository.save(transaction);

        enrollmentService.cancelEnrollment(lockedEnrollment.getEnrollmentCode(),
                "Trung tâm chưa nhận được tiền mặt; hủy bởi admin #" + adminId);
        expireSiblingPendingTransactions(saved);
        log.info("Admin {} cancelled unpaid cash transaction {} and enrollment {}",
                adminId, saved.getTransactionCode(), lockedEnrollment.getEnrollmentCode());

        return mapToTransactionResponse(saved);
    }

    @Override
    @Transactional
    public PaymentTransactionResponse cancelManualReviewTransaction(Long transactionId, Long adminId, String reason) {
        if (reason == null || reason.isBlank() || reason.trim().length() > 500) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "A cancellation reason between 1 and 500 characters is required.");
        }

        PaymentTransaction candidate = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        CourseEnrollment lockedEnrollment = candidate.getEnrollment() != null
                ? lockEnrollment(candidate.getEnrollment())
                : null;
        PaymentTransaction transaction = transactionRepository.findByIdWithLock(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        if (lockedEnrollment != null) transaction.setEnrollment(lockedEnrollment);

        if (transaction.getStatus() != PaymentStatus.MANUAL_REVIEW
                || transaction.getReconciliationType() != ReconciliationType.NEEDS_REVIEW) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "Only transactions pending manual review can be cancelled here.");
        }

        boolean hasSettledSibling = hasSuccessfulSibling(transaction);
        String auditNote = "Admin #" + adminId
                + " cancelled this transaction after manual review. External refund must be handled outside the system. Reason: "
                + reason.trim();
        String existingNote = transaction.getNote();
        transaction.setNote(existingNote == null || existingNote.isBlank()
                ? auditNote
                : existingNote + " | " + auditNote);
        transaction.setStatus(PaymentStatus.CANCELLED);
        transaction.setReconciliationType(ReconciliationType.NONE);
        PaymentTransaction saved = transactionRepository.save(transaction);

        CourseEnrollment enrollment = lockedEnrollment;
        if (!hasSettledSibling && enrollment != null
                && (enrollment.getStatus() == EnrollmentStatus.PENDING_PAYMENT
                || enrollment.getStatus() == EnrollmentStatus.PAID)) {
            enrollmentService.cancelEnrollment(enrollment.getEnrollmentCode(),
                    "Giao dịch bị admin hủy sau kiểm tra. Hoàn tiền xử lý ngoài hệ thống. Lý do: " + reason.trim());
        }

        expireSiblingPendingTransactions(saved);
        log.info("Admin {} cancelled manual-review transaction {}. External refund is handled outside the system.",
                adminId, saved.getTransactionCode());
        return mapToTransactionResponse(saved);
    }

    private boolean rejectCancelledPaymentCallback(
            PaymentTransaction transaction,
            PaymentWebhookLog webhookLog,
            String providerName) {
        if (transaction.getStatus() != PaymentStatus.CANCELLED) return false;

        String warning = "Payment callback arrived after admin cancellation; verify external refund.";
        if (transaction.getNote() == null || !transaction.getNote().contains(warning)) {
            transaction.setNote(transaction.getNote() == null || transaction.getNote().isBlank()
                    ? warning
                    : transaction.getNote() + " | " + warning);
            transactionRepository.save(transaction);
        }
        markWebhookForReview(webhookLog, providerName + " callback arrived after transaction cancellation; verify external refund.");
        log.warn("{} callback received for cancelled transaction {}; review external refund.",
                providerName, transaction.getTransactionCode());
        return true;
    }

    private PaymentTransaction findTransactionFromPayload(SepayWebhookPayload payload) {
        if (payload.getOrderCode() != null && !payload.getOrderCode().isBlank()) {
            PaymentTransaction txn = findTransactionByOrderCode(payload.getOrderCode().trim());
            if (txn != null) return txn;
        }

        String content = payload.getContent();
        if (content != null && !content.isBlank()) {
            return findTransactionByContent(content.trim());
        }

        return null;
    }

    private PaymentTransaction findTransactionByOrderCode(String orderCode) {
        Optional<PaymentTransaction> byRef = transactionRepository.findByReferenceCode(orderCode);
        if (byRef.isPresent()) return byRef.get();

        return transactionRepository.findByTransactionCode(orderCode).orElse(null);
    }

    private PaymentTransaction findTransactionByContent(String content) {
        Optional<PaymentTransaction> directRef = transactionRepository.findByReferenceCode(content);
        if (directRef.isPresent()) return directRef.get();

        PaymentTransaction byToeic = findTransactionByToeicPattern(content);
        if (byToeic != null) return byToeic;

        return findTransactionByEnrollmentPrefix(content);
    }

    private PaymentTransaction findTransactionByToeicPattern(String content) {
        Pattern pattern = Pattern.compile("TOEIC_(DK[0-9A-Za-z]+)(?:_.*)?");
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            String fullRef = matcher.group(0);
            Optional<PaymentTransaction> byParsedRef = transactionRepository.findByReferenceCode(fullRef);
            if (byParsedRef.isPresent()) return byParsedRef.get();

            String enrollmentCode = matcher.group(1);
            return findLatestTransactionByEnrollmentCode(enrollmentCode);
        }
        return null;
    }

    private PaymentTransaction findTransactionByEnrollmentPrefix(String content) {
        Pattern enrPattern = Pattern.compile("(DK[0-9A-Za-z]+|ENR[0-9A-Za-z]+)");
        Matcher enrMatcher = enrPattern.matcher(content);
        if (enrMatcher.find()) {
            String enrCode = enrMatcher.group(1);
            return findLatestTransactionByEnrollmentCode(enrCode);
        }
        return null;
    }

    private PaymentTransaction findLatestTransactionByEnrollmentCode(String enrollmentCode) {
        Optional<CourseEnrollment> enr = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrollmentCode);
        return enr.map(courseEnrollment -> transactionRepository
                .findTopByEnrollmentIdOrderByCreatedAtDesc(courseEnrollment.getId())
                .orElse(null)).orElse(null);
    }

    private void createReceiptIfNotExists(PaymentTransaction transaction, CourseEnrollment enrollment) {
        if (receiptRepository.findByTransactionId(transaction.getId()).isPresent()) {
            return;
        }

        String receiptCode = "BL" + DateTimeFormatter.ofPattern("yyyyMMdd").format(LocalDateTime.now())
                + String.format("%04d", transaction.getId() % 10000);

        CourseClass courseClass = enrollment.getCourseClass();
        Course course = courseClass != null ? courseClass.getCourse() : null;

        PaymentReceipt receipt = PaymentReceipt.builder()
                .receiptCode(receiptCode)
                .transaction(transaction)
                .studentName(enrollment.getStudentName())
                .courseName(course != null ? course.getCourseName() : "Khóa học TOEIC")
                .className(courseClass != null ? courseClass.getClassName() : "")
                .amountPaid(transaction.getAmount())
                .issuedAt(LocalDateTime.now())
                .build();

        try {
            receiptRepository.save(receipt);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Receipt already created concurrently for transaction: {}", transaction.getTransactionCode());
        }
    }

    private PaymentTransactionResponse mapToTransactionResponse(PaymentTransaction t) {
        Optional<PaymentReceipt> receiptOpt = receiptRepository.findByTransactionId(t.getId());
        return paymentMapper.toTransactionResponse(t, receiptOpt.map(PaymentReceipt::getReceiptCode).orElse(null));
    }

    private PaymentTransactionResponse mapToStudentTransactionResponse(PaymentTransaction transaction) {
        Optional<PaymentReceipt> receiptOpt = receiptRepository.findByTransactionId(transaction.getId());
        return paymentMapper.toStudentTransactionResponse(
                transaction, receiptOpt.map(PaymentReceipt::getReceiptCode).orElse(null));
    }

    private void assertStudentOrAdminAccess(Long ownerAccountId) {
        UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
        if (principal == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        if (principal.getRole() != RoleType.ADMIN && !Objects.equals(principal.getId(), ownerAccountId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }
    }

    private PaymentReceiptResponse mapToReceiptResponse(PaymentReceipt r) {
        return paymentMapper.toReceiptResponse(r);
    }

}
