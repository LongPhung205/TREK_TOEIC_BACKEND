package com.phungvanlong.trektoeic.enrollment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.ClassRegistrationWindow;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import com.phungvanlong.trektoeic.enrollment.scheduler.EnrollmentScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentSchedulerTest {

        @Mock
        private CourseEnrollmentRepository enrollmentRepository;

        @Mock
        private CourseClassRepository courseClassRepository;

        @Mock
        private PromotionVoucherRepository promotionVoucherRepository;

        @Mock
        private ClassRegistrationWindow registrationWindow;

        @InjectMocks
        private EnrollmentScheduler scheduler;

        private CourseEnrollment candidate;
        private CourseClass courseClass;

        @BeforeEach
        void setUp() {
                courseClass = CourseClass.builder()
                                .id(1L)
                                .classCode("TOEIC_K1")
                                .maxStudents(25)
                                .currentStudents(25)
                                .status(ClassStatus.FULL)
                                .build();

                candidate = CourseEnrollment.builder()
                                .id(100L)
                                .enrollmentCode("DK20261120003")
                                .courseClass(courseClass)
                                .status(EnrollmentStatus.PENDING_PAYMENT)
                                .holdExpiresAt(LocalDateTime.now().minusHours(1))
                                .build();
        }

        @Test
        @DisplayName("Should skip revocation if enrollment was marked PAID concurrently before lock")
        void shouldSkipRevocationIfAlreadyPaidConcurrently() {
                when(enrollmentRepository.findByStatusAndHoldExpiresAtBeforeAndIsDeletedFalse(
                                eq(EnrollmentStatus.PENDING_PAYMENT), any(LocalDateTime.class)))
                                .thenReturn(List.of(candidate));

                // When locked, enrollment is now PAID
                CourseEnrollment paidEnrollment = CourseEnrollment.builder()
                                .id(100L)
                                .enrollmentCode("DK20261120003")
                                .courseClass(courseClass)
                                .status(EnrollmentStatus.PAID)
                                .build();

                when(enrollmentRepository.findByIdWithLock(100L)).thenReturn(Optional.of(paidEnrollment));

                scheduler.sweepExpiredEnrollments();

                // Class seat should NOT be revoked
                assertEquals(25, courseClass.getCurrentStudents());
                assertEquals(ClassStatus.FULL, courseClass.getStatus());
                verify(courseClassRepository, never()).save(any(CourseClass.class));
                verify(enrollmentRepository, never()).save(any(CourseEnrollment.class));
        }

        @Test
        @DisplayName("Should safely revoke seat and reopen class when enrollment is truly expired")
        void shouldSafelyRevokeExpiredEnrollment() {
                when(registrationWindow.statusAfterSeatRelease(ClassStatus.FULL, null))
                                .thenReturn(ClassStatus.OPEN);
                when(enrollmentRepository.findByStatusAndHoldExpiresAtBeforeAndIsDeletedFalse(
                                eq(EnrollmentStatus.PENDING_PAYMENT), any(LocalDateTime.class)))
                                .thenReturn(List.of(candidate));
                when(enrollmentRepository.findByIdWithLock(100L)).thenReturn(Optional.of(candidate));
                when(courseClassRepository.findByIdWithLock(1L)).thenReturn(Optional.of(courseClass));

                scheduler.sweepExpiredEnrollments();

                assertEquals(EnrollmentStatus.EXPIRED, candidate.getStatus());
                assertEquals(24, courseClass.getCurrentStudents());
                assertEquals(ClassStatus.OPEN, courseClass.getStatus());

                verify(courseClassRepository).save(courseClass);
                verify(enrollmentRepository).save(candidate);
        }
}
