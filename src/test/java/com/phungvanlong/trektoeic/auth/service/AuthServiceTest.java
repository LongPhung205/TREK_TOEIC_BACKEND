package com.phungvanlong.trektoeic.auth.service;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.AccountIdentityRepository;
import com.phungvanlong.trektoeic.account.repository.RoleRepository;
import com.phungvanlong.trektoeic.account.repository.StudentProfileRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.auth.dto.request.ForgotPasswordRequest;
import com.phungvanlong.trektoeic.auth.dto.request.LoginRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RegisterRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RegisterTempData;
import com.phungvanlong.trektoeic.auth.dto.request.ResetPasswordRequest;
import com.phungvanlong.trektoeic.auth.dto.request.VerifyOtpRequest;
import com.phungvanlong.trektoeic.auth.dto.response.AuthResponse;
import com.phungvanlong.trektoeic.auth.dto.response.RegisterResponse;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;
import com.phungvanlong.trektoeic.auth.entity.PasswordResetToken;
import com.phungvanlong.trektoeic.auth.entity.AccountSession;
import com.phungvanlong.trektoeic.auth.mapper.AuthMapper;
import com.phungvanlong.trektoeic.auth.repository.AccountSessionRepository;
import com.phungvanlong.trektoeic.auth.repository.PasswordResetTokenRepository;
import com.phungvanlong.trektoeic.auth.service.impl.AuthServiceImpl;
import com.phungvanlong.trektoeic.auth.google.GoogleAccountLinkService;
import com.phungvanlong.trektoeic.auth.google.GoogleCredentialVerifier;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.servlet.http.HttpServletResponse;
import io.jsonwebtoken.Claims;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AccountIdentityRepository accountIdentityRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private UserProfileRepository userProfileRepository;
    @Mock
    private StudentProfileRepository studentProfileRepository;
    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock
    private AccountSessionRepository accountSessionRepository;

    @Mock
    private OtpService otpService;
    @Mock
    private EmailService emailService;
    @Mock
    private TokenBlacklistService tokenBlacklistService;
    @Mock
    private JwtTokenProvider tokenProvider;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthMapper authMapper;
    @Mock
    private GoogleCredentialVerifier googleCredentialVerifier;
    @Mock
    private GoogleAccountLinkService googleAccountLinkService;
    @Mock
    private HttpServletResponse servletResponse;

    @InjectMocks
    private AuthServiceImpl authService;

    private Role userRole;
    private Role studentRole;

    @BeforeEach
    void setUp() {
        userRole = Role.builder()
                .id(1)
                .roleCode(RoleType.USER)
                .roleName("Người dùng")
                .build();
        studentRole = Role.builder()
                .id(2)
                .roleCode(RoleType.STUDENT)
                .roleName("Học viên")
                .build();
    }

    @Test
    void register_WhenEmailExists_ShouldThrowException() {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Nguyen Van B")
                .email("student@test.com")
                .phoneNumber("0912345678")
                .password("Password123@")
                .build();

        when(accountRepository.existsByEmail("student@test.com")).thenReturn(true);

        AppException ex = assertThrows(AppException.class, () -> authService.register(request, "127.0.0.1"));
        assertEquals(ErrorCode.EMAIL_EXISTED, ex.getErrorCode());
    }

    @Test
    void register_WhenValid_ShouldSaveToRedisAndSendEmail() {
        RegisterRequest request = RegisterRequest.builder()
                .fullName("Nguyen Van B")
                .email("student@test.com")
                .phoneNumber("0912345678")
                .password("Password123@")
                .targetScore(650)
                .build();

        when(accountRepository.existsByEmail(anyString())).thenReturn(false);
        when(accountRepository.existsByPhoneNumber(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPw");
        when(otpService.generateOtp("student@test.com")).thenReturn("123456");

        RegisterResponse response = authService.register(request, "127.0.0.1");

        assertNotNull(response);
        assertEquals("student@test.com", response.getEmail());
        verify(otpService).saveRegistrationData(eq("student@test.com"), any(RegisterTempData.class), eq(300L));
        verify(emailService).sendOtpEmail(eq("student@test.com"), eq("Nguyen Van B"), eq("123456"), any(Locale.class));
    }

    @Test
    void verifyOtp_WhenOtpInvalid_ShouldThrowException() {
        VerifyOtpRequest request = VerifyOtpRequest.builder()
                .email("student@test.com")
                .otp("000000")
                .build();

        when(otpService.verifyOtp("student@test.com", "000000")).thenReturn(false);

        AppException ex = assertThrows(AppException.class, () -> authService.verifyOtp(request));
        assertEquals(ErrorCode.OTP_INVALID, ex.getErrorCode());
    }

    @Test
    void verifyOtp_WhenValid_ShouldPersistAccountAndProfiles() {
        VerifyOtpRequest request = VerifyOtpRequest.builder()
                .email("student@test.com")
                .otp("123456")
                .build();

        RegisterTempData tempData = RegisterTempData.builder()
                .fullName("Nguyen Van B")
                .email("student@test.com")
                .phoneNumber("0912345678")
                .passwordHash("hashedPw")
                .targetScore(650)
                .build();

        when(otpService.verifyOtp("student@test.com", "123456")).thenReturn(true);
        when(otpService.getRegistrationData("student@test.com", RegisterTempData.class)).thenReturn(tempData);
        when(accountRepository.existsByEmail("student@test.com")).thenReturn(false);
        when(roleRepository.findByRoleCode(RoleType.USER)).thenReturn(Optional.of(userRole));

        Account savedAccount = Account.builder()
                .id(100L)
                .email("student@test.com")
                .build();
        when(accountRepository.save(any(Account.class))).thenReturn(savedAccount);

        authService.verifyOtp(request);

        verify(accountRepository).save(any(Account.class));
        verify(userProfileRepository).save(any());
        verify(studentProfileRepository).save(any());
        verify(otpService).deleteRegistrationData("student@test.com");
    }

    @Test
    void login_WhenCredentialsCorrect_ShouldReturnTokens() {
        LoginRequest request = LoginRequest.builder()
                .identifier("student@test.com")
                .password("Password123@")
                .rememberMe(false)
                .build();

        Account account = Account.builder()
                .id(1L)
                .email("student@test.com")
                .phoneNumber("0912345678")
                .passwordHash("hashedPw")
                .role(studentRole)
                .statusAccount(AccountStatus.ACTIVE)
                .failedAttempts(0)
                .build();

        when(accountRepository.findByIdentifier("student@test.com")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("Password123@", "hashedPw")).thenReturn(true);
        when(tokenProvider.generateAccessToken(1L, "student@test.com", RoleType.STUDENT, 0L, 42L)).thenReturn("mockAccessToken");
        when(tokenProvider.generateRefreshToken(1L, false)).thenReturn("mockRefreshToken");
        when(tokenProvider.extractTokenId("mockRefreshToken")).thenReturn("refresh-jti");
        when(accountSessionRepository.saveAndFlush(any(AccountSession.class))).thenAnswer(invocation -> {
            AccountSession session = invocation.getArgument(0);
            session.setId(42L);
            return session;
        });
        when(tokenProvider.getRefreshTokenExpirationInMs()).thenReturn(604800000L);
        when(authMapper.toUserInfoResponse(any(), any(), any())).thenReturn(UserInfoResponse.builder().email("student@test.com").build());

        AuthResponse response = authService.login(request, "127.0.0.1", "Chrome", servletResponse);

        assertNotNull(response);
        assertEquals("mockAccessToken", response.getAccessToken());
        assertEquals("mockRefreshToken", response.getRefreshToken());
        verify(tokenBlacklistService).saveRefreshToken("student@test.com", "refresh-jti", 604800000L);
        verify(accountSessionRepository).saveAndFlush(any(AccountSession.class));
    }

    @Test
    void login_WhenPasswordIncorrect5Times_ShouldLockAccount() {
        LoginRequest request = LoginRequest.builder()
                .identifier("student@test.com")
                .password("WrongPassword")
                .build();

        Account account = Account.builder()
                .id(1L)
                .email("student@test.com")
                .passwordHash("hashedPw")
                .role(studentRole)
                .statusAccount(AccountStatus.ACTIVE)
                .failedAttempts(4) // 4 prior failed attempts -> 5th will lock
                .build();

        when(accountRepository.findByIdentifier("student@test.com")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("WrongPassword", "hashedPw")).thenReturn(false);

        AppException ex = assertThrows(AppException.class, () -> authService.login(request, "127.0.0.1", "Chrome", servletResponse));
        assertEquals(ErrorCode.ACCOUNT_LOCKED, ex.getErrorCode());
        assertNotNull(account.getLockUntil());
        assertEquals(5, account.getFailedAttempts());
        verify(accountRepository).saveAndFlush(account);
    }

    @Test
    void login_WhenPasswordIncorrectLessThan5Times_ShouldIncrementAttemptsAndNotLock() {
        LoginRequest request = LoginRequest.builder()
                .identifier("student@test.com")
                .password("WrongPassword")
                .build();

        Account account = Account.builder()
                .id(1L)
                .email("student@test.com")
                .passwordHash("hashedPw")
                .role(studentRole)
                .statusAccount(AccountStatus.ACTIVE)
                .failedAttempts(1)
                .build();

        when(accountRepository.findByIdentifier("student@test.com")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches("WrongPassword", "hashedPw")).thenReturn(false);

        AppException ex = assertThrows(AppException.class, () -> authService.login(request, "127.0.0.1", "Chrome", servletResponse));
        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex.getErrorCode());
        assertNull(account.getLockUntil());
        assertEquals(2, account.getFailedAttempts());
        verify(accountRepository).saveAndFlush(account);
    }

    @Test
    void logout_ShouldBlacklistAccessTokenAndRevokeRefreshToken() {
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        when(claims.getId()).thenReturn("access-jti");
        when(tokenProvider.extractClaims("mockAccess")).thenReturn(claims);
        when(tokenProvider.getRemainingTtl(claims)).thenReturn(50000L);
        when(tokenProvider.extractTokenId("mockRefresh")).thenReturn("refresh-jti");

        authService.logout("mockAccess", "mockRefresh", servletResponse);

        verify(tokenBlacklistService).blacklistAccessToken("access-jti", 50000L);
        verify(tokenBlacklistService).deleteRefreshToken("refresh-jti");
    }

    @Test
    void forgotPassword_WhenValidEmail_ShouldInvalidateOldTokensAndSendEmail() {
        ForgotPasswordRequest request = 
                ForgotPasswordRequest.builder()
                .email("student@test.com")
                .build();

        Account account = Account.builder()
                .id(1L)
                .email("student@test.com")
                .build();

        when(accountRepository.findByEmail("student@test.com")).thenReturn(Optional.of(account));
        when(userProfileRepository.findById(1L)).thenReturn(Optional.empty());

        authService.forgotPassword(request);

        verify(passwordResetTokenRepository).invalidateActiveTokensByAccount(account);
        verify(passwordResetTokenRepository).save(any(PasswordResetToken.class));
        verify(emailService).sendResetPasswordEmail(eq("student@test.com"), eq("Học viên"), anyString(), any(Locale.class));
    }

    @Test
    void resetPassword_WhenValidToken_ShouldUpdatePassword() {
        ResetPasswordRequest request = ResetPasswordRequest.builder()
                .token("valid-uuid-token")
                .password("NewPassword123@")
                .confirmPassword("NewPassword123@")
                .build();

        Account account = Account.builder().id(1L).email("student@test.com").build();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .account(account)
                .token("valid-uuid-token")
                .expiresAt(LocalDateTime.now().plusMinutes(10))
                .isUsed(false)
                .build();

        when(passwordResetTokenRepository.findByTokenAndIsUsedFalse("valid-uuid-token")).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("NewPassword123@")).thenReturn("newHashedPw");

        authService.resetPassword(request);

        assertEquals("newHashedPw", account.getPasswordHash());
        assertTrue(resetToken.isUsed());
        verify(accountRepository).save(account);
        verify(passwordResetTokenRepository).save(resetToken);
    }

    @Test
    void googleOnlyAccountCannotUsePasswordLogin() {
        Account account = Account.builder().id(21L).email("google@test.com").phoneNumber(null)
                .passwordHash(null).role(userRole).statusAccount(AccountStatus.ACTIVE).build();
        when(accountRepository.findByIdentifier("google@test.com")).thenReturn(Optional.of(account));

        AppException exception = assertThrows(AppException.class, () -> authService.login(
                LoginRequest.builder().identifier("google@test.com").password("not-a-password").build(),
                "127.0.0.1", "Chrome", servletResponse));

        assertEquals(ErrorCode.INVALID_CREDENTIALS, exception.getErrorCode());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(accountSessionRepository, never()).save(any());
    }
}

