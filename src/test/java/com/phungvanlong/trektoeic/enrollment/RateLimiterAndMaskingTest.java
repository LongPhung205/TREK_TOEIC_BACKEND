package com.phungvanlong.trektoeic.enrollment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.enrollment.dto.response.EnrollmentResponse;
import com.phungvanlong.trektoeic.enrollment.entity.CourseEnrollment;
import com.phungvanlong.trektoeic.enrollment.enums.EnrollmentStatus;
import com.phungvanlong.trektoeic.enrollment.mapper.EnrollmentMapper;
import com.phungvanlong.trektoeic.enrollment.repository.CourseEnrollmentRepository;
import com.phungvanlong.trektoeic.enrollment.service.impl.EnrollmentServiceImpl;
import com.phungvanlong.trektoeic.security.ratelimit.RateLimiterService;
import com.phungvanlong.trektoeic.security.user.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class RateLimiterAndMaskingTest {

    @Mock
    private CourseEnrollmentRepository enrollmentRepository;

    @Mock
    private EnrollmentMapper enrollmentMapper;

    @InjectMocks
    private EnrollmentServiceImpl enrollmentService;

    private RateLimiterService rateLimiterService;

    @BeforeEach
    void setUp() {
        rateLimiterService = new RateLimiterService();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("RateLimiter: 15 request đầu tiên thành công, request thứ 16 bị từ chối")
    void testRateLimiter_SlidingWindowMax15() {
        String clientIp = "192.168.1.100";
        String action = "apply-voucher";

        for (int i = 0; i < 15; i++) {
            boolean acquired = rateLimiterService.tryAcquire(clientIp, action, 15, 60);
            assertTrue(acquired, "Request " + (i + 1) + " phải được chấp thuận");
        }

        // 16th request must fail
        boolean sixteenth = rateLimiterService.tryAcquire(clientIp, action, 15, 60);
        assertFalse(sixteenth, "Request thứ 16 phải bị rate limit");

        // Different IP is still permitted
        boolean otherIp = rateLimiterService.tryAcquire("10.0.0.1", action, 15, 60);
        assertTrue(otherIp, "Client IP khác vẫn được phép request");
    }

    @Test
    @DisplayName("RateLimiter: Redis-backed tryAcquire increments and checks limit")
    void testRateLimiter_RedisBacked() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);

        RateLimiterService redisRateLimiter = new RateLimiterService(redisTemplate);

        when(valueOps.increment("ratelimit:apply-voucher:1.2.3.4")).thenReturn(1L);
        assertTrue(redisRateLimiter.tryAcquire("1.2.3.4", "apply-voucher", 5, 60));

        when(valueOps.increment("ratelimit:apply-voucher:1.2.3.4")).thenReturn(6L);
        assertFalse(redisRateLimiter.tryAcquire("1.2.3.4", "apply-voucher", 5, 60));
    }

    @Test
    @DisplayName("IDOR Protection: Khách vãng lai xem đơn bị che mờ số điện thoại và email")
    void testGetEnrollmentByCode_GuestCaller_MasksPII() {
        String code = "DK202611050001";
        CourseEnrollment enrollment = CourseEnrollment.builder()
                .enrollmentCode(code)
                .studentName("Nguyen Van A")
                .studentPhone("0981234567")
                .studentEmail("nguyenvana@gmail.com")
                .finalFee(new BigDecimal("3500000.00"))
                .status(EnrollmentStatus.PENDING_PAYMENT)
                .holdExpiresAt(LocalDateTime.now().plusHours(24))
                .courseClass(CourseClass.builder().className("Lớp TOEIC 650+").build())
                .build();

        EnrollmentResponse rawResponse = EnrollmentResponse.builder()
                .enrollmentCode(code)
                .studentName("Nguyen Van A")
                .studentPhone("0981234567")
                .studentEmail("nguyenvana@gmail.com")
                .build();

        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(code))
                .thenReturn(Optional.of(enrollment));
        when(enrollmentMapper.toResponse(enrollment)).thenReturn(rawResponse);

        // SecurityContext is null/guest
        EnrollmentResponse result = enrollmentService.getEnrollmentByCode(code);

        assertEquals("098****567", result.getStudentPhone());
        assertEquals("n***a@gmail.com", result.getStudentEmail());
    }

    @Test
    @DisplayName("IDOR Protection: Chủ sở hữu đơn xem đơn được hiển thị đầy đủ thông tin")
    void testGetEnrollmentByCode_OwnerCaller_ShowsFullPII() {
        String code = "DK202611050002";

        CourseEnrollment enrollment = CourseEnrollment.builder()
                .enrollmentCode(code)
                .accountId(99L)
                .studentName("Le Thi B")
                .studentPhone("0912345678")
                .studentEmail("owner@gmail.com")
                .status(EnrollmentStatus.PENDING_PAYMENT)
                .build();

        EnrollmentResponse rawResponse = EnrollmentResponse.builder()
                .enrollmentCode(code)
                .studentName("Le Thi B")
                .studentPhone("0912345678")
                .studentEmail("owner@gmail.com")
                .build();

        when(enrollmentRepository.findByEnrollmentCodeAndIsDeletedFalse(code))
                .thenReturn(Optional.of(enrollment));
        when(enrollmentMapper.toResponse(enrollment)).thenReturn(rawResponse);

        // Mock owner in SecurityContext
        UserPrincipal principal = UserPrincipal.create(99L, "owner@gmail.com", RoleType.STUDENT);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);

        EnrollmentResponse result = enrollmentService.getEnrollmentByCode(code);

        assertEquals("0912345678", result.getStudentPhone());
        assertEquals("owner@gmail.com", result.getStudentEmail());
    }
}
