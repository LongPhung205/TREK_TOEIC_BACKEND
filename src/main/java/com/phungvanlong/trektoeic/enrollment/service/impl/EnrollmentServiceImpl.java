package com.phungvanlong.trektoeic.enrollment.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.RoleRepository;
import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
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
import com.phungvanlong.trektoeic.enrollment.service.EnrollmentService;
import com.phungvanlong.trektoeic.enrollment.service.VoucherService;
import com.phungvanlong.trektoeic.payment.enums.PaymentStatus;
import com.phungvanlong.trektoeic.payment.repository.PaymentTransactionRepository;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Service implementation for course enrollment and 24-hour seat reservation.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements EnrollmentService {

    private static final DateTimeFormatter DATE_CODE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CourseEnrollmentRepository enrollmentRepository;
    private final AccountRepository accountRepository;
    private final RoleRepository roleRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final CourseClassRepository courseClassRepository;
    private final ClassRegistrationWindow registrationWindow;
    private final PromotionVoucherRepository promotionVoucherRepository;
    private final VoucherService voucherService;
    private final EnrollmentMapper enrollmentMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public EnrollmentResponse createEnrollment(Long currentUserId, CreateEnrollmentRequest request) {
        if (currentUserId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        if (!request.isTermsAgreed()) {
            throw new AppException(ErrorCode.TERMS_NOT_AGREED);
        }

        // Acquire Pessimistic Write Lock on CourseClass to serialize concurrent registrations for this class
        CourseClass courseClass = courseClassRepository.findByIdWithLock(request.getClassId())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        if (courseClass.getStartDate() != null && registrationWindow.isClosed(courseClass.getStartDate())) {
            throw new AppException(ErrorCode.CLASS_NOT_OPEN);
        }

        if (courseClass.getStatus() != ClassStatus.OPEN) {
            throw new AppException(ErrorCode.CLASS_NOT_OPEN);
        }

        if (courseClass.getCurrentStudents() >= courseClass.getMaxStudents()) {
            throw new AppException(ErrorCode.CLASS_FULL);
        }

        // Prevent duplicate registration for both logged-in and guest users INSIDE the class lock
        List<EnrollmentStatus> activeStatuses = List.of(EnrollmentStatus.PENDING_PAYMENT, EnrollmentStatus.PAID);
        boolean duplicateExists = enrollmentRepository.existsActiveEnrollment(
                request.getClassId(),
                currentUserId,
                request.getStudentEmail().trim(),
                request.getStudentPhone().trim(),
                activeStatuses
        );
        if (duplicateExists) {
            throw new AppException(ErrorCode.ENROLLMENT_ALREADY_EXISTS);
        }

        Course course = courseClass.getCourse();
        BigDecimal baseFee = course.getDiscountedFee() != null ? course.getDiscountedFee() : course.getOriginalFee();
        BigDecimal discountAmount = BigDecimal.ZERO;
        PromotionVoucher appliedVoucher = null;

        // Apply voucher if provided (acquires Pessimistic Write Lock on voucher)
        if (request.getVoucherCode() != null && !request.getVoucherCode().trim().isEmpty()) {
            appliedVoucher = voucherService.validateAndLockVoucher(request.getVoucherCode().trim(), baseFee);
            discountAmount = voucherService.calculateDiscountAmount(appliedVoucher, baseFee);

            appliedVoucher.setUsedCount(appliedVoucher.getUsedCount() + 1);
            promotionVoucherRepository.save(appliedVoucher);
        }

        BigDecimal finalFee = baseFee.subtract(discountAmount);
        if (finalFee.compareTo(BigDecimal.ZERO) < 0) {
            finalFee = BigDecimal.ZERO;
        }

        // Increment class student count
        courseClass.setCurrentStudents(courseClass.getCurrentStudents() + 1);
        if (courseClass.getCurrentStudents() >= courseClass.getMaxStudents()) {
            courseClass.setStatus(ClassStatus.FULL);
        }
        courseClassRepository.save(courseClass);

        // Generate collision-safe unique enrollment code
        String enrollmentCode = generateUniqueEnrollmentCode();
        LocalDateTime holdExpiresAt = registrationWindow.holdExpiresAt(
                courseClass.getStartDate(), registrationWindow.currentTime());

        CourseEnrollment enrollment = CourseEnrollment.builder()
                .enrollmentCode(enrollmentCode)
                .courseClass(courseClass)
                .accountId(currentUserId)
                .studentName(request.getStudentName().trim())
                .studentPhone(request.getStudentPhone().trim())
                .studentEmail(request.getStudentEmail().trim().toLowerCase())
                .originalFee(baseFee)
                .discountAmount(discountAmount)
                .finalFee(finalFee)
                .voucher(appliedVoucher)
                .status(EnrollmentStatus.PENDING_PAYMENT)
                .holdExpiresAt(holdExpiresAt)
                .note(request.getNote())
                .build();

        CourseEnrollment savedEnrollment = enrollmentRepository.save(enrollment);

        // Capture locale from HTTP thread before async event handling
        Locale locale = LocaleContextHolder.getLocale();

        // Publish domain event for decoupled email notification
        eventPublisher.publishEvent(new EnrollmentCreatedEvent(
                this,
                savedEnrollment.getStudentEmail(),
                savedEnrollment.getStudentName(),
                savedEnrollment.getEnrollmentCode(),
                course.getCourseName(),
                courseClass.getClassName(),
                courseClass.getScheduleText(),
                savedEnrollment.getFinalFee(),
                savedEnrollment.getHoldExpiresAt(),
                locale
        ));

        log.info("Created enrollment reservation code: {} for student: {} in class: {}",
                savedEnrollment.getEnrollmentCode(), savedEnrollment.getStudentName(), courseClass.getClassCode());

        return enrollmentMapper.toResponse(savedEnrollment);
    }

    @Override
    @Transactional(readOnly = true)
    public EnrollmentResponse getEnrollmentByCode(String enrollmentCode) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrollmentCode)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));
        EnrollmentResponse response = enrollmentMapper.toResponse(enrollment);

        // IDOR protection: mask personal data if caller is neither owner nor admin
        UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
        boolean isOwner = principal != null && enrollment.getAccountId() != null
                && principal.getId().equals(enrollment.getAccountId());
        boolean isAdmin = principal != null && principal.getRole() == RoleType.ADMIN;

        if (!isOwner && !isAdmin) {
            response.setStudentPhone(maskPhone(response.getStudentPhone()));
            response.setStudentEmail(maskEmail(response.getStudentEmail()));
        }

        return response;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 3);
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        String[] parts = email.split("@", 2);
        String name = parts[0];
        String domain = parts[1];
        if (name.length() <= 2) {
            return name.charAt(0) + "***@" + domain;
        }
        return name.charAt(0) + "***" + name.charAt(name.length() - 1) + "@" + domain;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> getMyEnrollments(Long currentUserId, Pageable pageable) {
        if (currentUserId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        Page<CourseEnrollment> page = enrollmentRepository
                .findByAccountIdAndIsDeletedFalseOrderByCreatedAtDesc(currentUserId, pageable);

        List<EnrollmentResponse> content = page.getContent().stream()
                .map(enrollmentMapper::toResponse)
                .toList();

        return PageResponse.<EnrollmentResponse>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    @Override
    @Transactional
    public EnrollmentResponse confirmPayment(String enrollmentCode) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrollmentCode)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        if (!paymentTransactionRepository.existsByEnrollmentIdAndStatus(enrollment.getId(), PaymentStatus.SUCCESS)) {
            throw new AppException(ErrorCode.VALIDATION_FAILED,
                    "Chưa có giao dịch thanh toán thành công. Vui lòng đối soát giao dịch trước khi xác nhận đơn.");
        }

        if (enrollment.getStatus() == EnrollmentStatus.PAID) {
            promoteAccountToStudent(enrollment.getAccountId(), enrollmentCode);
            return enrollmentMapper.toResponse(enrollment);
        }

        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED || enrollment.getStatus() == EnrollmentStatus.EXPIRED) {
            throw new AppException(ErrorCode.ENROLLMENT_CANNOT_BE_CONFIRMED);
        }

        promoteAccountToStudent(enrollment.getAccountId(), enrollmentCode);
        enrollment.setStatus(EnrollmentStatus.PAID);
        CourseEnrollment saved = enrollmentRepository.save(enrollment);
        log.info("Confirmed paid enrollment: {}", enrollmentCode);
        return enrollmentMapper.toResponse(saved);
    }

    private void promoteAccountToStudent(Long accountId, String enrollmentCode) {
        if (accountId == null) {
            return;
        }

        Account account = accountRepository.findById(accountId).orElse(null);
        if (account == null || account.getRole() == null || account.getRole().getRoleCode() != RoleType.USER) {
            return;
        }

        Role studentRole = roleRepository.findByRoleCode(RoleType.STUDENT)
                .orElseThrow(() -> new IllegalStateException("STUDENT role is not configured"));
        account.setRole(studentRole);
        accountRepository.save(account);
        log.info("Promoted account {} to STUDENT after successful course enrollment {}", accountId, enrollmentCode);
    }

    @Override
    @Transactional
    public EnrollmentResponse cancelEnrollment(String enrollmentCode, String reason) {
        CourseEnrollment enrollment = enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(enrollmentCode)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        if (enrollment.getStatus() == EnrollmentStatus.CANCELLED) {
            return enrollmentMapper.toResponse(enrollment);
        }

        EnrollmentStatus oldStatus = enrollment.getStatus();
        enrollment.setStatus(EnrollmentStatus.CANCELLED);
        if (reason != null && !reason.trim().isEmpty()) {
            enrollment.setNote((enrollment.getNote() != null ? enrollment.getNote() + " | Lý do hủy: " : "Lý do hủy: ") + reason.trim());
        }

        // If the enrollment was active, release the seat back to the class
        if (oldStatus == EnrollmentStatus.PENDING_PAYMENT || oldStatus == EnrollmentStatus.PAID) {
            CourseClass courseClass = enrollment.getCourseClass();
            if (courseClass != null) {
                int current = courseClass.getCurrentStudents();
                if (current > 0) {
                    courseClass.setCurrentStudents(current - 1);
                }
                courseClass.setStatus(registrationWindow.statusAfterSeatRelease(
                        courseClass.getStatus(), courseClass.getStartDate()));
                courseClassRepository.save(courseClass);
            }

            // Refund promotion voucher used count if applied
            PromotionVoucher voucher = enrollment.getVoucher();
            if (voucher != null) {
                int usedCount = voucher.getUsedCount();
                if (usedCount > 0) {
                    voucher.setUsedCount(usedCount - 1);
                }
                promotionVoucherRepository.save(voucher);
            }
        }

        CourseEnrollment saved = enrollmentRepository.save(enrollment);
        log.info("Admin cancelled enrollment code: {}, oldStatus: {}, reason: {}", enrollmentCode, oldStatus, reason);
        return enrollmentMapper.toResponse(saved);
    }

    private String generateUniqueEnrollmentCode() {
        String todayPrefix = "DK" + LocalDate.now().format(DATE_CODE_FORMATTER);
        String code;
        do {
            int randomDigits = SECURE_RANDOM.nextInt(9000) + 1000;
            code = todayPrefix + randomDigits;
        } while (enrollmentRepository.existsByEnrollmentCode(code));
        return code;
    }
}

