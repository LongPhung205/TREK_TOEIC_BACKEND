package com.phungvanlong.trektoeic.enrollment.service.impl;

import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.course.entity.Course;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final CourseClassRepository courseClassRepository;
    private final PromotionVoucherRepository promotionVoucherRepository;
    private final VoucherService voucherService;
    private final EnrollmentMapper enrollmentMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public EnrollmentResponse createEnrollment(Long currentUserId, CreateEnrollmentRequest request) {
        if (!request.isTermsAgreed()) {
            throw new AppException(ErrorCode.TERMS_NOT_AGREED);
        }

        // Prevent duplicate registration for both logged-in and guest users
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

        // Acquire Pessimistic Write Lock on CourseClass
        CourseClass courseClass = courseClassRepository.findByIdWithLock(request.getClassId())
                .orElseThrow(() -> new AppException(ErrorCode.CLASS_NOT_FOUND));

        if (courseClass.getStatus() != ClassStatus.OPEN) {
            throw new AppException(ErrorCode.CLASS_NOT_OPEN);
        }

        if (courseClass.getCurrentStudents() >= courseClass.getMaxStudents()) {
            throw new AppException(ErrorCode.CLASS_FULL);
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
        LocalDateTime holdExpiresAt = LocalDateTime.now().plusHours(24);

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
                savedEnrollment.getHoldExpiresAt()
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
        return enrollmentMapper.toResponse(enrollment);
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

