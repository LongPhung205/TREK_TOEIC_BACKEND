package com.phungvanlong.trektoeic.enrollment;

import static org.junit.jupiter.api.Assertions.*;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class EnrollmentConcurrencyRepositoryTest {

    @Autowired
    private CourseEnrollmentRepository enrollmentRepository;

    @Test
    @DisplayName("Should declare findByIdWithLock on CourseEnrollment")
    void shouldFindByIdWithLock() {
        Optional<CourseEnrollment> enr = enrollmentRepository.findByIdWithLock(999999L);
        assertNotNull(enr);
    }

    @Test
    @DisplayName("Should declare findByEnrollmentCodeWithLock on CourseEnrollment")
    void shouldFindByEnrollmentCodeWithLock() {
        Optional<CourseEnrollment> enr = enrollmentRepository.findByEnrollmentCodeWithLock("DK_NON_EXISTENT");
        assertNotNull(enr);
    }
}
