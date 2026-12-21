package com.phungvanlong.trektoeic.enrollment;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import com.phungvanlong.trektoeic.course.repository.CourseClassRepository;
import com.phungvanlong.trektoeic.course.service.ClassRegistrationWindow;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.repository.PromotionVoucherRepository;
import com.phungvanlong.trektoeic.enrollment.scheduler.EnrollmentScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentRegistrationCutoffSchedulerTest {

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

    @Test
    void schedulerClosesClassesAtDMinusOne() {
        when(registrationWindow.currentTime()).thenReturn(LocalDateTime.of(2027, 1, 9, 0, 0));

        scheduler.closeRegistrationAtCutoff();

        verify(courseClassRepository).closeRegistrationForUpcomingClasses(
                eq(LocalDate.of(2027, 1, 9)),
                eq(LocalDate.of(2027, 1, 10)),
                eq(List.of(ClassStatus.OPEN, ClassStatus.FULL)),
                eq(ClassStatus.REGISTRATION_CLOSED));
    }
}
