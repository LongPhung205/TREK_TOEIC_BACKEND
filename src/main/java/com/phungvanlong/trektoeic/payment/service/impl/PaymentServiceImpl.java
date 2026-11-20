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

    private final SepayProperties sepayProperties;
    private final PaymentTransactionRepository transactionRepository;
    private final PaymentMethodRepository methodRepository;
    private final PaymentWebhookLogRepository webhookLogRepository;
    private final PaymentReceiptRepository receiptRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseClassRepository courseClassRepository;
    private final AccountRepository accountRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public SepayInitResponse initSepayCheckout(Long currentUserId, InitSepayPaymentRequest request) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(request.getEnrollmentCode())
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        if (enrollment.getStatus() == EnrollmentStatus.PAID) {
            throw new AppException(ErrorCode.ENROLLMENT_ALREADY_CONFIRMED);
        }
        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED || enrollment.getStatus() == EnrollmentStatus.EXPIRED) {
            throw new AppException(ErrorCode.ENROLLMENT_CANNOT_BE_CONFIRMED);
        }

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

        PaymentMethod method = methodRepository.findByMethodCode("SEPAY_SANDBOX")
                .orElseGet(() -> methodRepository.save(PaymentMethod.builder()
                        .methodCode("SEPAY_SANDBOX")
                        .methodName("Cổng thanh toán SePay Sandbox")
                        .isActive(true)
                        .build()));

        // Generate unique transaction code and reference code
        String transactionCode = "TXN" + System.currentTimeMillis();
        // Append unique suffix so each payment attempt creates a fresh session on SePay Sandbox
        String referenceCode = sepayProperties.getOrderPrefix() + enrollment.getEnrollmentCode() + "_" + (System.currentTimeMillis() % 100000);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(sepayProperties.getTransactionTimeoutMinutes());

        // Construct SePay Checkout Gateway URL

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

        String paymentMethod = (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank())
                ? request.getPaymentMethod().trim()
                : "BANK_TRANSFER";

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

        String signature = generateSepaySignature(signedParams, sepayProperties.getSecretKey());

        // 1. Request direct session URL from SePay Sandbox /init (which returns 302 with order_id and trace_id)
        String directCheckoutUrl = requestDirectCheckoutUrlFromSepay(signedParams, signature);

        // 2. Fallback to query parameterized URL if network call is unavailable
        String baseCheckoutUrl = sepayProperties.getCheckoutUrl();
        if (baseCheckoutUrl != null && baseCheckoutUrl.endsWith("/init")) {
            baseCheckoutUrl = baseCheckoutUrl.substring(0, baseCheckoutUrl.length() - 5);
        }
        UriComponentsBuilder checkoutBuilder = UriComponentsBuilder.fromUriString(baseCheckoutUrl);
        signedParams.forEach(checkoutBuilder::queryParam);
        checkoutBuilder.queryParam("signature", signature);
        String fallbackCheckoutUrl = checkoutBuilder.build().encode(StandardCharsets.UTF_8).toUriString();

        String checkoutUrl = (directCheckoutUrl != null && !directCheckoutUrl.isBlank())
                ? directCheckoutUrl
                : fallbackCheckoutUrl;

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
            return Map.of("success", true, "message", "Ignored duplicate webhook");
        }

        // Verify API Token if configured
        if (authHeader != null && sepayProperties.getApiToken() != null && !sepayProperties.getApiToken().isBlank()) {
            String token = authHeader.replace("Apikey ", "").replace("Bearer ", "").trim();
            if (!token.equals(sepayProperties.getApiToken()) && !token.equals(sepayProperties.getSecretKey())) {
                log.warn("SePay webhook invalid token received: {}", token);
            }
        }

        PaymentWebhookLog webhookLog = PaymentWebhookLog.builder()
                .gatewayName("SEPAY_SANDBOX")
                .idempotencyKey(idempotencyKey)
                .payloadJson(rawPayload != null ? rawPayload : "")
                .processedStatus(WebhookProcessStatus.PROCESSED)
                .build();

        try {
            webhookLogRepository.saveAndFlush(webhookLog);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Concurrent duplicate webhook caught by unique constraint on idempotency key: {}", idempotencyKey);
            return Map.of("success", true, "message", "Ignored duplicate concurrent webhook");
        }

        try {
            // Find target transaction candidate
            PaymentTransaction candidate = findTransactionFromPayload(payload);
            if (candidate == null) {
                log.warn("SePay webhook: No matching transaction found for payload: {}", payload);
                webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
                webhookLog.setErrorMessage("No matching transaction found in database");
                webhookLogRepository.save(webhookLog);
                return Map.of("success", false, "message", "Transaction not found");
            }

            // Acquire Pessimistic Write Lock on PaymentTransaction
            PaymentTransaction transaction = transactionRepository.findByIdWithLock(candidate.getId())
                    .orElse(candidate);

            // Idempotency check inside the critical section
            if (transaction.getStatus() == PaymentStatus.SUCCESS) {
                log.info("Transaction {} already confirmed as SUCCESS. Skipping duplicate processing.", transaction.getTransactionCode());
                return Map.of("success", true, "message", "Transaction already confirmed");
            }

            BigDecimal transferAmount = payload.getTransferAmount() != null
                    ? payload.getTransferAmount()
                    : (payload.getAmount() != null ? payload.getAmount() : BigDecimal.ZERO);

            if (transferAmount.compareTo(transaction.getAmount()) >= 0) {
                CourseEnrollment enrollment = transaction.getEnrollment();

                // Check for late payment when enrollment has already expired / been swept
                if (enrollment != null && (enrollment.getStatus() == EnrollmentStatus.EXPIRED || enrollment.getStatus() == EnrollmentStatus.CANCELLED)) {
                    CourseClass courseClass = enrollment.getCourseClass();
                    if (courseClass != null) {
                        CourseClass lockedClass = courseClassRepository.findByIdWithLock(courseClass.getId())
                                .orElse(courseClass);

                        if (lockedClass.getCurrentStudents() < lockedClass.getMaxStudents()) {
                            // Reclaim seat
                            lockedClass.setCurrentStudents(lockedClass.getCurrentStudents() + 1);
                            if (lockedClass.getCurrentStudents() >= lockedClass.getMaxStudents()) {
                                lockedClass.setStatus(ClassStatus.FULL);
                            }
                            courseClassRepository.save(lockedClass);
                            enrollment.setStatus(EnrollmentStatus.PAID);
                            enrollment.setNote((enrollment.getNote() != null ? enrollment.getNote() + " | " : "") + "Khôi phục giữ chỗ sau thanh toán trễ");
                            enrollmentRepository.save(enrollment);
                        } else {
                            // Overbooking scenario: class is full!
                            transaction.setStatus(PaymentStatus.MANUAL_REVIEW);
                            transaction.setNote("THANH TOÁN THÀNH CÔNG NHƯNG LỚP ĐÃ ĐỦ SĨ SỐ (OVERBOOKING). Cần hoàn tiền hoặc chuyển lớp.");
                            transactionRepository.save(transaction);
                            webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
                            webhookLog.setErrorMessage("Class full - sent to manual review for refund/transfer");
                            webhookLogRepository.save(webhookLog);
                            return Map.of("success", true, "message", "Class full - sent to manual review for refund/transfer");
                        }
                    }
                } else if (enrollment != null) {
                    enrollment.setStatus(EnrollmentStatus.PAID);
                    enrollmentRepository.save(enrollment);
                }

                // Success Payment
                transaction.setStatus(PaymentStatus.SUCCESS);
                transaction.setGatewayTransactionId(payload.getReferenceCode() != null ? payload.getReferenceCode() : String.valueOf(payload.getId()));
                transaction.setPaidAt(LocalDateTime.now());
                transactionRepository.save(transaction);

                // Create Payment Receipt
                createReceiptIfNotExists(transaction, enrollment);

                log.info("SePay Webhook successfully processed for transaction: {}, enrollment: {}",
                        transaction.getTransactionCode(), enrollment != null ? enrollment.getEnrollmentCode() : "N/A");
            } else {
                // Insufficient amount -> MANUAL_REVIEW
                transaction.setStatus(PaymentStatus.MANUAL_REVIEW);
                transaction.setNote("Thiếu tiền: Đã chuyển " + transferAmount + " VNĐ / Cần đóng " + transaction.getAmount() + " VNĐ");
                transactionRepository.save(transaction);
                log.warn("SePay Webhook: Insufficient payment amount for transaction: {}", transaction.getTransactionCode());
            }

            webhookLogRepository.save(webhookLog);
            return Map.of("success", true, "message", "Webhook processed successfully");

        } catch (Exception ex) {
            log.error("Error processing SePay webhook: ", ex);
            webhookLog.setProcessedStatus(WebhookProcessStatus.ERROR);
            webhookLog.setErrorMessage(ex.getMessage());
            webhookLogRepository.save(webhookLog);
            return Map.of("success", false, "error", ex.getMessage());
        }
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
        // 1. By order_code
        if (payload.getOrderCode() != null && !payload.getOrderCode().isBlank()) {
            Optional<PaymentTransaction> byRef = transactionRepository.findByReferenceCode(payload.getOrderCode().trim());
            if (byRef.isPresent()) return byRef.get();

            Optional<PaymentTransaction> byTxn = transactionRepository.findByTransactionCode(payload.getOrderCode().trim());
            if (byTxn.isPresent()) return byTxn.get();
        }

        // 2. By content string matching pattern
        String content = payload.getContent();
        if (content != null && !content.isBlank()) {
            // Check direct reference
            Optional<PaymentTransaction> directRef = transactionRepository.findByReferenceCode(content.trim());
            if (directRef.isPresent()) return directRef.get();

            // Check if contains TOEIC_...
            Pattern pattern = Pattern.compile("TOEIC_(DK[0-9A-Za-z]+)(?:_.*)?");
            Matcher matcher = pattern.matcher(content);
            if (matcher.find()) {
                String fullRef = matcher.group(0);
                Optional<PaymentTransaction> byParsedRef = transactionRepository.findByReferenceCode(fullRef);
                if (byParsedRef.isPresent()) return byParsedRef.get();

                String enrollmentCode = matcher.group(1);
                Optional<CourseEnrollment> enr = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrollmentCode);
                if (enr.isPresent()) {
                    return transactionRepository.findTopByEnrollmentIdOrderByCreatedAtDesc(enr.get().getId()).orElse(null);
                }
            }

            // Check if contains enrollment code prefix DK... or ENR...
            Pattern enrPattern = Pattern.compile("(DK[0-9A-Za-z]+|ENR[0-9A-Za-z]+)");
            Matcher enrMatcher = enrPattern.matcher(content);
            if (enrMatcher.find()) {
                String enrCode = enrMatcher.group(1);
                Optional<CourseEnrollment> enr = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrCode);
                if (enr.isPresent()) {
                    return transactionRepository.findTopByEnrollmentIdOrderByCreatedAtDesc(enr.get().getId()).orElse(null);
                }
            }
        }

        return null;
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
        CourseEnrollment enr = t.getEnrollment();
        CourseClass cc = enr != null ? enr.getCourseClass() : null;
        Course course = cc != null ? cc.getCourse() : null;

        Optional<PaymentReceipt> receiptOpt = receiptRepository.findByTransactionId(t.getId());

        return PaymentTransactionResponse.builder()
                .id(t.getId())
                .transactionCode(t.getTransactionCode())
                .enrollmentCode(enr != null ? enr.getEnrollmentCode() : null)
                .studentName(enr != null ? enr.getStudentName() : null)
                .studentEmail(enr != null ? enr.getStudentEmail() : null)
                .studentPhone(enr != null ? enr.getStudentPhone() : null)
                .courseName(course != null ? course.getCourseName() : null)
                .className(cc != null ? cc.getClassName() : null)
                .amount(t.getAmount())
                .referenceCode(t.getReferenceCode())
                .gatewayTransactionId(t.getGatewayTransactionId())
                .status(t.getStatus())
                .checkoutUrl(t.getCheckoutUrl())
                .receiptCode(receiptOpt.map(PaymentReceipt::getReceiptCode).orElse(null))
                .expiresAt(t.getExpiresAt())
                .paidAt(t.getPaidAt())
                .createdAt(t.getCreatedAt())
                .note(t.getNote())
                .build();
    }

    private PaymentReceiptResponse mapToReceiptResponse(PaymentReceipt r) {
        PaymentTransaction t = r.getTransaction();
        CourseEnrollment enr = t != null ? t.getEnrollment() : null;

        return PaymentReceiptResponse.builder()
                .receiptCode(r.getReceiptCode())
                .transactionCode(t != null ? t.getTransactionCode() : null)
                .enrollmentCode(enr != null ? enr.getEnrollmentCode() : null)
                .studentName(r.getStudentName())
                .courseName(r.getCourseName())
                .className(r.getClassName())
                .amountPaid(r.getAmountPaid())
                .pdfUrl(r.getPdfUrl())
                .issuedAt(r.getIssuedAt())
                .build();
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
