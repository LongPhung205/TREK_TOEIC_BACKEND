package com.phungvanlong.trektoeic.enrollment.service;

import com.phungvanlong.trektoeic.common.dto.PageResponse;
import com.phungvanlong.trektoeic.enrollment.dto.request.CreateEnrollmentRequest;
import com.phungvanlong.trektoeic.enrollment.dto.response.EnrollmentResponse;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for course enrollment and seat reservation operations.
 */
public interface EnrollmentService {

    /**
     * Create course enrollment and reserve a seat for 24 hours.
     * Prevents race condition via pessimistic locking on class and voucher.
     *
     * @param currentUserId Authenticated account ID (null if guest checkout)
     * @param request Enrollment form payload
     * @return Created enrollment details
     */
    EnrollmentResponse createEnrollment(Long currentUserId, CreateEnrollmentRequest request);

    /**
     * Lookup enrollment reservation details by unique enrollment code.
     *
     * @param enrollmentCode Unique code (e.g. DK202411001)
     * @return Enrollment details
     */
    EnrollmentResponse getEnrollmentByCode(String enrollmentCode);

    /**
     * Get paginated enrollment history for the currently authenticated user.
     *
     * @param currentUserId Authenticated account ID
     * @param pageable Pagination and sorting criteria
     * @return Paginated enrollment history
     */
    PageResponse<EnrollmentResponse> getMyEnrollments(Long currentUserId, Pageable pageable);

    /**
     * Admin action: Confirm payment for an enrollment, marking it as PAID.
     *
     * @param enrollmentCode Unique enrollment reservation code
     * @return Updated enrollment response
     */
    EnrollmentResponse confirmPayment(String enrollmentCode);

    /**
     * Admin action: Manually cancel an enrollment, immediately releasing occupied seat and refunding voucher.
     *
     * @param enrollmentCode Unique enrollment reservation code
     * @param reason Optional cancellation reason
     * @return Updated enrollment response
     */
    EnrollmentResponse cancelEnrollment(String enrollmentCode, String reason);
}

