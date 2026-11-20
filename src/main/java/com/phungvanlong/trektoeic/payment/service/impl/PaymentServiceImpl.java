package com.phungvanlong.trektoeic.payment.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.payment.config.SepayProperties;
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
import com.phungvanlong.trektoeic.payment.enums.WebhookProcessStatus;
import com.phungvanlong.trektoeic.payment.mapper.PaymentMapper;
import com.phungvanlong.trektoeic.payment.repository.PaymentMethodRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentReceiptRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import com.phungvanlong.trektoeic.payment.repository.PaymentWebhookLogRepository;
import com.phungvanlong.trektoeic.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private static final String SEPAY_SANDBOX = "SEPAY_SANDBOX";
    private static final String INIT_PATH = "/init";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_SUCCESS = "success";

    private final SepayProperties sepayProperties;
    private final PaymentTransactionRepository transactionRepository;
    private final PaymentMethodRepository methodRepository;
    private final PaymentWebhookLogRepository webhookLogRepository;
    private final PaymentReceiptRepository receiptRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseClassRepository courseClassRepository;
    private final AccountRepository accountRepository;
    private final PaymentMapper paymentMapper;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public SepayInitResponse initSepayCheckout(Long currentUserId, InitSepayPaymentRequest request) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(request.getEnrollmentCode())
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        validateEnrollmentStatus(enrollment);

        Account account = resolveAccountForEnrollment(currentUserId, enrollment);

        CourseClass courseClass = enrollment.getCourseClass();
        String courseName = courseClass != null && courseClass.getCourse() != null ? courseClass.getCourse().getCourseName() : "Khóa học TOEIC";
        String className = courseClass != null ? courseClass.getClassName() : "";

        // Check if an unexpired PENDING transaction already exists for this enrollment (prevents duplicate transaction storm)
        Optional<PaymentTransaction> existingActiveTx = transactionRepository
                .findFirstByEnrollmentIdAndStatusAndExpiresAtAfter(enrollment.getId(), PaymentStatus.PENDING, LocalDateTime.now());

        if (existingActiveTx.isPresent()) {
            PaymentTransaction activeTx = existingActiveTx.get();
            log.info("Reusing existing active payment transaction: {} for enrollment: {}",
                    activeTx.getTransactionCode(), enrollment.getEnrollmentCode());
            return buildInitResponse(activeTx, enrollment, courseName, className);
        }

        PaymentMethod method = getOrCreateSepayPaymentMethod();

        String transactionCode = "TXN" + System.currentTimeMillis();
        String referenceCode = sepayProperties.getOrderPrefix() + enrollment.getEnrollmentCode() + "_" + (System.currentTimeMillis() % 100000);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(sepayProperties.getTransactionTimeoutMinutes());

        String paymentMethod = (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank())
                ? request.getPaymentMethod().trim()
                : "BANK_TRANSFER";

        Map<String, String> signedParams = buildSignedParams(referenceCode, transactionCode, enrollment, paymentMethod);
        String signature = generateSepaySignature(signedParams, sepayProperties.getSecretKey());
        String checkoutUrl = resolveCheckoutUrl(signedParams, signature);

        PaymentTransaction transaction = PaymentTransaction.builder()
                .transactionCode(transactionCode)
                .enrollment(enrollment)
                .account(account)
                .method(method)
                .amount(enrollment.getFinalFee())
                .referenceCode(referenceCode)
                .status(PaymentStatus.PENDING)
                .checkoutUrl(checkoutUrl)
                .expiresAt(expiresAt)
                .note(request.getNote())
                .build();

        PaymentTransaction saved = transactionRepository.save(transaction);
        log.info("Initialized SePay Sandbox payment transaction: {} for enrollment: {}", transactionCode, enrollment.getEnrollmentCode());

        return SepayInitResponse.builder()
                .transactionCode(saved.getTransactionCode())
                .checkoutUrl(checkoutUrl)
                .amount(saved.getAmount())
                .referenceCode(saved.getReferenceCode())
                .expiresAt(saved.getExpiresAt())
                .enrollmentCode(enrollment.getEnrollmentCode())
                .courseName(courseName)
                .className(className)
                .studentName(enrollment.getStudentName())
                .build();
    }

    private void validateEnrollmentStatus(CourseEnrollment enrollment) {
        if (enrollment.getStatus() == EnrollmentStatus.PAID) {
            throw new AppException(ErrorCode.ENROLLMENT_ALREADY_CONFIRMED);
        }
        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED || enrollment.getStatus() == EnrollmentStatus.EXPIRED) {
            throw new AppException(ErrorCode.ENROLLMENT_CANNOT_BE_CONFIRMED);
        }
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

    private SepayInitResponse buildInitResponse(PaymentTransaction activeTx, CourseEnrollment enrollment, String courseName, String className) {
        return SepayInitResponse.builder()
                .transactionCode(activeTx.getTransactionCode())
                .checkoutUrl(activeTx.getCheckoutUrl())
                .amount(activeTx.getAmount())
                .referenceCode(activeTx.getReferenceCode())
                .expiresAt(activeTx.getExpiresAt())
                .enrollmentCode(enrollment.getEnrollmentCode())
                .courseName(courseName)
                .className(className)
                .studentName(enrollment.getStudentName())
                .build();
    }

    private PaymentMethod getOrCreateSepayPaymentMethod() {
        return methodRepository.findByMethodCode(SEPAY_SANDBOX)
                .orElseGet(() -> methodRepository.save(PaymentMethod.builder()
                        .methodCode(SEPAY_SANDBOX)
                        .methodName("Cổng thanh toán SePay Sandbox")
                        .isActive(true)
                        .build()));
    }

    private Map<String, String> buildSignedParams(String referenceCode, String transactionCode, CourseEnrollment enrollment, String paymentMethod) {
        String returnUrlWithParams = UriComponentsBuilder.fromUriString(sepayProperties.getReturnUrl())
                .queryParam("orderCode", referenceCode)
                .queryParam("txn", transactionCode)
                .build()
                .toUriString();

        String cancelUrlWithParams = UriComponentsBuilder.fromUriString(sepayProperties.getCancelUrl())
                .queryParam("orderCode", referenceCode)
                .queryParam("txn", transactionCode)
                .build()
                .toUriString();

        Map<String, String> signedParams = new LinkedHashMap<>();
        signedParams.put("operation", "PURCHASE");
        signedParams.put("payment_method", paymentMethod);
        signedParams.put("order_invoice_number", referenceCode);
        signedParams.put("order_amount", String.valueOf(enrollment.getFinalFee().longValue()));
        signedParams.put("currency", "VND");
        signedParams.put("order_description", "Thanh toan hoc phi " + referenceCode);
        signedParams.put("success_url", returnUrlWithParams);
        signedParams.put("cancel_url", cancelUrlWithParams);
        signedParams.put("merchant", sepayProperties.getMerchantId());
        return signedParams;
    }

    private String resolveCheckoutUrl(Map<String, String> signedParams, String signature) {
        String directCheckoutUrl = requestDirectCheckoutUrlFromSepay(signedParams, signature);
        if (directCheckoutUrl != null && !directCheckoutUrl.isBlank()) {
            return directCheckoutUrl;
        }

        String baseCheckoutUrl = sepayProperties.getCheckoutUrl();
        if (baseCheckoutUrl != null && baseCheckoutUrl.endsWith(INIT_PATH)) {
            baseCheckoutUrl = baseCheckoutUrl.substring(0, baseCheckoutUrl.length() - INIT_PATH.length());
        }
        UriComponentsBuilder checkoutBuilder = UriComponentsBuilder.fromUriString(baseCheckoutUrl);
        signedParams.forEach(checkoutBuilder::queryParam);
        checkoutBuilder.queryParam("signature", signature);
        return checkoutBuilder.build().encode(StandardCharsets.UTF_8).toUriString();
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentTransactionResponse getTransactionByCode(String transactionCode) {
        PaymentTransaction transaction = transactionRepository.findByTransactionCode(transactionCode)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));
        return mapToTransactionResponse(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentTransactionResponse getTransactionByEnrollmentCode(String enrollmentCode) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrollmentCode)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        PaymentTransaction transaction = transactionRepository.findTopByEnrollmentIdOrderByCreatedAtDesc(enrollment.getId())
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));

        return mapToTransactionResponse(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentReceiptResponse getReceiptByTransactionCode(String transactionCode) {
        PaymentReceipt receipt = receiptRepository.findByTransactionTransactionCode(transactionCode)
                .orElseThrow(() -> new AppException(ErrorCode.RECEIPT_NOT_FOUND));

        return mapToReceiptResponse(receipt);
    }

    @Override
    @Transactional
    public Map<String, Object> processSepayWebhook(String authHeader, SepayWebhookPayload payload, String rawPayload) {
        String webhookId = payload.getId() != null ? String.valueOf(payload.getId())
                : (payload.getReferenceCode() != null ? payload.getReferenceCode() : UUID.randomUUID().toString());
        String idempotencyKey = "SEPAY_" + webhookId;

        // Check Idempotency
        if (webhookLogRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.warn("SePay webhook duplicate detected for key: {}. Skipping processing.", idempotencyKey);
            return webhookResponse(true, "Ignored duplicate webhook");
        }

        validateApiToken(authHeader);

        PaymentWebhookLog webhookLog = PaymentWebhookLog.builder()
                .gatewayName(SEPAY_SANDBOX)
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

            // Acquire Pessimistic Write Lock on PaymentTransaction
            PaymentTransaction transaction = transactionRepository.findByIdWithLock(candidate.getId())
                    .orElse(candidate);

            // Idempotency check inside the critical section
            if (transaction.getStatus() == PaymentStatus.SUCCESS) {
                log.info("Transaction {} already confirmed as SUCCESS. Skipping duplicate processing.", transaction.getTransactionCode());
                return webhookResponse(true, "Transaction already confirmed");
            }

            BigDecimal transferAmount = payload.getTransferAmount() != null
                    ? payload.getTransferAmount()
                    : (payload.getAmount() != null ? payload.getAmount() : BigDecimal.ZERO);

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

    private void validateApiToken(String authHeader) {
        if (authHeader != null && sepayProperties.getApiToken() != null && !sepayProperties.getApiToken().isBlank()) {
            String token = authHeader.replace("Apikey ", "").replace("Bearer ", "").trim();
            if (!token.equals(sepayProperties.getApiToken()) && !token.equals(sepayProperties.getSecretKey())) {
                log.warn("SePay webhook invalid token received: {}", token);
            }
        }
    }

    private void handleInsufficientPayment(PaymentTransaction transaction, BigDecimal transferAmount) {
        transaction.setStatus(PaymentStatus.MANUAL_REVIEW);
        transaction.setNote("Thiếu tiền: Đã chuyển " + transferAmount + " VNĐ / Cần đóng " + transaction.getAmount() + " VNĐ");
        transactionRepository.save(transaction);
        log.warn("SePay Webhook: Insufficient payment amount for transaction: {}", transaction.getTransactionCode());
    }

    private Map<String, Object> handleLatePaymentIfApplicable(PaymentTransaction transaction, PaymentWebhookLog webhookLog) {
        CourseEnrollment enrollment = transaction.getEnrollment();
        if (enrollment == null) {
            return null;
        }
        if (enrollment.getStatus() == EnrollmentStatus.EXPIRED || enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
            return handleExpiredEnrollmentReallocation(transaction, enrollment, webhookLog);
        }
        enrollment.setStatus(EnrollmentStatus.PAID);
        enrollmentRepository.save(enrollment);
        return null;
    }

    private Map<String, Object> handleExpiredEnrollmentReallocation(
            PaymentTransaction transaction, CourseEnrollment enrollment, PaymentWebhookLog webhookLog) {
        CourseClass courseClass = enrollment.getCourseClass();
        if (courseClass == null) {
            return null;
        }
        CourseClass lockedClass = courseClassRepository.findByIdWithLock(courseClass.getId())
                .orElse(courseClass);

        if (lockedClass.getCurrentStudents() < lockedClass.getMaxStudents()) {
            lockedClass.setCurrentStudents(lockedClass.getCurrentStudents() + 1);
            if (lockedClass.getCurrentStudents() >= lockedClass.getMaxStudents()) {
                lockedClass.setStatus(ClassStatus.FULL);
            }
            courseClassRepository.save(lockedClass);
            enrollment.setStatus(EnrollmentStatus.PAID);
            enrollment.setNote((enrollment.getNote() != null ? enrollment.getNote() + " | " : "") + "Khôi phục giữ chỗ sau thanh toán trễ");
            enrollmentRepository.save(enrollment);
            return null;
        }

        // Overbooking scenario: class is full!
        transaction.setStatus(PaymentStatus.MANUAL_REVIEW);
        transaction.setNote("THANH TOÁN THÀNH CÔNG NHƯNG LỚP ĐÃ ĐỦ SĨ SỐ (OVERBOOKING). Cần hoàn tiền hoặc chuyển lớp.");
        transactionRepository.save(transaction);
        webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
        webhookLog.setErrorMessage("Class full - sent to manual review for refund/transfer");
        webhookLogRepository.save(webhookLog);
        return webhookResponse(true, "Class full - sent to manual review for refund/transfer");
    }

    private void handlePaymentSuccess(PaymentTransaction transaction, SepayWebhookPayload payload) {
        transaction.setStatus(PaymentStatus.SUCCESS);
        transaction.setGatewayTransactionId(payload.getReferenceCode() != null ? payload.getReferenceCode() : String.valueOf(payload.getId()));
        transaction.setPaidAt(LocalDateTime.now());
        transactionRepository.save(transaction);
        createReceiptIfNotExists(transaction, transaction.getEnrollment());
        log.info("SePay Webhook successfully processed for transaction: {}, enrollment: {}",
                transaction.getTransactionCode(), transaction.getEnrollment() != null ? transaction.getEnrollment().getEnrollmentCode() : "N/A");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentTransactionResponse> getMyPaymentHistory(Long currentUserId, Pageable pageable) {
        Page<PaymentTransaction> page = transactionRepository.findByAccountIdOrderByCreatedAtDesc(currentUserId, pageable);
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
    public PageResponse<PaymentTransactionResponse> getAllTransactionsForAdmin(PaymentStatus status, Pageable pageable) {
        Page<PaymentTransaction> page = (status != null)
                ? transactionRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : transactionRepository.findAllByOrderByCreatedAtDesc(pageable);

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

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        stats.put("successCount", successCount);
        stats.put("pendingCount", pendingCount);
        stats.put("reviewCount", reviewCount);
        stats.put("failedCount", failedCount);
        return stats;
    }

    @Override
    @Transactional
    public PaymentTransactionResponse manualConfirmTransaction(Long transactionId, String note) {
        PaymentTransaction transaction = transactionRepository.findByIdWithLock(transactionId)
                .orElseThrow(() -> new AppException(ErrorCode.TRANSACTION_NOT_FOUND));

        if (transaction.getStatus() == PaymentStatus.SUCCESS) {
            return mapToTransactionResponse(transaction);
        }

        transaction.setStatus(PaymentStatus.SUCCESS);
        transaction.setPaidAt(LocalDateTime.now());
        if (note != null && !note.isBlank()) {
            transaction.setNote(note.trim());
        }
        PaymentTransaction saved = transactionRepository.save(transaction);

        CourseEnrollment enrollment = saved.getEnrollment();
        if (enrollment != null) {
            enrollment.setStatus(EnrollmentStatus.PAID);
            enrollmentRepository.save(enrollment);
            createReceiptIfNotExists(saved, enrollment);
        }
        log.info("Admin manually confirmed payment transaction: {}", saved.getTransactionCode());

        return mapToTransactionResponse(saved);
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

    private PaymentReceiptResponse mapToReceiptResponse(PaymentReceipt r) {
        return paymentMapper.toReceiptResponse(r);
    }

    private String generateSepaySignature(Map<String, String> params, String secretKey) {
        if (secretKey == null || secretKey.isBlank()) {
            return "";
        }
        List<String> fieldOrder = List.of(
                "operation",
                "payment_method",
                "order_invoice_number",
                "order_amount",
                "currency",
                "order_description",
                "customer_id",
                "agreement_id",
                "agreement_name",
                "agreement_type",
                "agreement_payment_frequency",
                "agreement_amount_per_payment",
                "success_url",
                "error_url",
                "cancel_url",
                "merchant",
                "order_id"
        );
        List<String> signedParts = new ArrayList<>();
        for (String field : fieldOrder) {
            String val = params.get(field);
            if (val != null) {
                signedParts.add(field + "=" + val);
            }
        }
        String raw = String.join(",", signedParts);
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] hash = mac.doFinal(raw.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            log.error("Failed to generate SePay signature", e);
            return "";
        }
    }

    private String requestDirectCheckoutUrlFromSepay(Map<String, String> signedParams, String signature) {
        try {
            String initUrl = sepayProperties.getCheckoutUrl();
            if (initUrl == null || initUrl.isBlank()) {
                initUrl = "https://pay-sandbox.sepay.vn/v1/checkout/init";
            } else if (!initUrl.endsWith("/init")) {
                initUrl = initUrl + "/init";
            }

            Map<String, String> bodyParams = new LinkedHashMap<>(signedParams);
            bodyParams.put("signature", signature);

            String formBody = bodyParams.entrySet().stream()
                    .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                    .collect(Collectors.joining("&"));

            HttpClient client = HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(initUrl))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 302 || response.statusCode() == 301) {
                Optional<String> location = response.headers().firstValue("Location");
                if (location.isPresent() && !location.get().isBlank()) {
                    log.info("Obtained direct SePay Sandbox checkout location: {}", location.get());
                    return location.get();
                }
            } else {
                log.warn("SePay Sandbox /init returned status code: {}, body: {}", response.statusCode(), response.body());
            }
        } catch (Exception e) {
            log.warn("Could not retrieve direct redirect from SePay /init, fallback to parameterized URL: {}", e.getMessage());
        }
        return null;
    }
}
