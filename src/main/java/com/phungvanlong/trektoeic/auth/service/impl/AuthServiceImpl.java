package com.phungvanlong.trektoeic.auth.service.impl;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountIdentity;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.entity.StudentProfile;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.IdentityProvider;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountIdentityRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.RoleRepository;
import com.phungvanlong.trektoeic.account.repository.StudentProfileRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.auth.dto.request.ForgotPasswordRequest;
import com.phungvanlong.trektoeic.auth.dto.request.GoogleLinkVerificationRequest;
import com.phungvanlong.trektoeic.auth.dto.request.GoogleLoginRequest;
import com.phungvanlong.trektoeic.auth.dto.request.LoginRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RefreshTokenRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RegisterRequest;
import com.phungvanlong.trektoeic.auth.dto.request.RegisterTempData;
import com.phungvanlong.trektoeic.auth.dto.request.ResendOtpRequest;
import com.phungvanlong.trektoeic.auth.dto.request.ResetPasswordRequest;
import com.phungvanlong.trektoeic.auth.dto.request.VerifyOtpRequest;
import com.phungvanlong.trektoeic.auth.dto.response.AuthResponse;
import com.phungvanlong.trektoeic.auth.dto.response.GoogleLoginResult;
import com.phungvanlong.trektoeic.auth.dto.response.RegisterResponse;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;
import com.phungvanlong.trektoeic.auth.entity.AccountSession;
import com.phungvanlong.trektoeic.auth.entity.PasswordResetToken;
import com.phungvanlong.trektoeic.auth.mapper.AuthMapper;
import com.phungvanlong.trektoeic.auth.repository.AccountSessionRepository;
import com.phungvanlong.trektoeic.auth.repository.PasswordResetTokenRepository;
import com.phungvanlong.trektoeic.auth.service.AuthService;
import com.phungvanlong.trektoeic.auth.google.GoogleAccountLinkService;
import com.phungvanlong.trektoeic.auth.google.GoogleCredentialVerifier;
import com.phungvanlong.trektoeic.auth.google.GoogleIdentityClaims;
import com.phungvanlong.trektoeic.auth.cookie.AuthCookieFactory;
import com.phungvanlong.trektoeic.auth.service.EmailService;
import com.phungvanlong.trektoeic.auth.service.OtpService;
import com.phungvanlong.trektoeic.auth.service.TokenBlacklistService;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.security.jwt.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private final AccountRepository accountRepository;
    private final AccountIdentityRepository accountIdentityRepository;
    private final RoleRepository roleRepository;
    private final UserProfileRepository userProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final AccountSessionRepository accountSessionRepository;

    private final OtpService otpService;
    private final EmailService emailService;
    private final TokenBlacklistService tokenBlacklistService;
    private final JwtTokenProvider tokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final AuthMapper authMapper;
    private final GoogleCredentialVerifier googleCredentialVerifier;
    private final GoogleAccountLinkService googleAccountLinkService;

    @Value("${app.base-url:http://localhost:4200}")
    private String baseUrl;

    @Value("${app.security.max-failed-attempts:5}")
    private int maxFailedAttempts = 5;

    @Value("${app.security.lock-duration-minutes:5}")
    private int lockDurationMinutes = 5;

    @Value("${auth.cookie.secure:false}")
    private boolean authCookieSecure;

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request, String clientIp) {
        if (accountRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        if (accountRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new AppException(ErrorCode.PHONE_EXISTED);
        }

        if (request.getTargetScore() != null && request.getTargetScore() % 5 != 0) {
            throw new AppException(ErrorCode.VALIDATION_FAILED, MessageUtils.getMessage("validation.target_score_divisible_by_5"));
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());

        RegisterTempData tempData = RegisterTempData.builder()
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .phoneNumber(request.getPhoneNumber().trim())
                .passwordHash(passwordHash)
                .targetScore(request.getTargetScore())
                .registrationIp(clientIp)
                .build();

        // Lưu dữ liệu đăng ký tạm vào Redis TTL 300 giây (5 phút)
        otpService.saveRegistrationData(request.getEmail(), tempData, 300L);

        // Sinh mã OTP 6 số và lưu vào Redis
        String otp = otpService.generateOtp(request.getEmail());

        // Gửi email OTP kích hoạt bất đồng bộ với Locale hiện tại
        Locale locale = LocaleContextHolder.getLocale();
        emailService.sendOtpEmail(request.getEmail(), request.getFullName(), otp, locale);

        return RegisterResponse.builder()
                .email(request.getEmail())
                .message(MessageUtils.getMessage("auth.otp_sent_to_email"))
                .cooldownSeconds(60)
                .build();
    }

    @Override
    @Transactional
    public void verifyOtp(VerifyOtpRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        boolean isValidOtp = otpService.verifyOtp(email, request.getOtp().trim());
        if (!isValidOtp) {
            throw new AppException(ErrorCode.OTP_INVALID);
        }

        RegisterTempData tempData = otpService.getRegistrationData(email, RegisterTempData.class);
        if (tempData == null) {
            throw new AppException(ErrorCode.OTP_EXPIRED);
        }

        if (accountRepository.existsByEmail(email)) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        Role userRole = roleRepository.findByRoleCode(RoleType.USER)
                .orElseThrow(() -> new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION, "Không tìm thấy vai trò USER trong hệ thống"));

        Account account = Account.builder()
                .email(tempData.getEmail())
                .phoneNumber(tempData.getPhoneNumber())
                .passwordHash(tempData.getPasswordHash())
                .role(userRole)
                .statusAccount(AccountStatus.ACTIVE)
                .registrationIp(tempData.getRegistrationIp())
                .failedAttempts(0)
                .build();

        Account savedAccount = accountRepository.save(account);

        UserProfile userProfile = UserProfile.builder()
                .account(savedAccount)
                .fullName(tempData.getFullName())
                .build();
        userProfileRepository.save(userProfile);

        if (tempData.getTargetScore() != null) {
            StudentProfile studentProfile = StudentProfile.builder()
                    .account(savedAccount)
                    .targetScore(tempData.getTargetScore())
                    .build();
            studentProfileRepository.save(studentProfile);
        }

        otpService.deleteRegistrationData(email);
        log.info("Successfully activated and created account id={} for email={}", savedAccount.getId(), email);
    }

    @Override
    public void resendOtp(ResendOtpRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        RegisterTempData tempData = otpService.getRegistrationData(email, RegisterTempData.class);
        if (tempData == null) {
            throw new AppException(ErrorCode.USER_NOT_FOUND, MessageUtils.getMessage("auth.registration_session_expired"));
        }

        if (!otpService.canResendOtp(email)) {
            throw new AppException(ErrorCode.OTP_COOLDOWN);
        }

        String newOtp = otpService.generateOtp(email);
        Locale locale = LocaleContextHolder.getLocale();
        emailService.sendOtpEmail(email, tempData.getFullName(), newOtp, locale);
        log.info("Resent OTP for email={}", email);
    }

    @Override
    @Transactional(noRollbackFor = AppException.class)
    public AuthResponse login(LoginRequest request, String clientIp, String userAgent, HttpServletResponse servletResponse) {
        String identifier = request.getIdentifier().trim();

        Account account = accountRepository.findByIdentifier(identifier)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS));

        // Kiểm tra xem tài khoản có đang bị khóa tạm thời không
        if (account.getLockUntil() != null) {
            if (account.getLockUntil().isAfter(LocalDateTime.now())) {
                long remainingMinutes = Duration.between(LocalDateTime.now(), account.getLockUntil()).toMinutes() + 1;
                throw new AppException(ErrorCode.ACCOUNT_LOCKED,
                        MessageUtils.getMessage("auth.account_locked_attempts", maxFailedAttempts, remainingMinutes));
            } else {
                // Khóa đã hết hạn, mở khóa lại
                account.setLockUntil(null);
                account.setFailedAttempts(0);
                accountRepository.saveAndFlush(account);
            }
        }

        if (account.getStatusAccount() == AccountStatus.PENDING) {
            throw new AppException(ErrorCode.ACCOUNT_NOT_ACTIVE);
        }

        if (account.getStatusAccount() == AccountStatus.BANNED) {
            throw new AppException(ErrorCode.ACCOUNT_BANNED);
        }

        if (account.getPasswordHash() == null || !passwordEncoder.matches(request.getPassword(), account.getPasswordHash())) {
            int attempts = account.getFailedAttempts() + 1;
            account.setFailedAttempts(attempts);

            if (attempts >= maxFailedAttempts) {
                account.setLockUntil(LocalDateTime.now().plusMinutes(lockDurationMinutes));
                accountRepository.saveAndFlush(account);
                throw new AppException(ErrorCode.ACCOUNT_LOCKED,
                        MessageUtils.getMessage("auth.account_locked_attempts", maxFailedAttempts, lockDurationMinutes));
            }

            accountRepository.saveAndFlush(account);
            int remainingAttempts = maxFailedAttempts - attempts;
            throw new AppException(ErrorCode.INVALID_CREDENTIALS,
                    MessageUtils.getMessage("auth.invalid_credentials_remaining", remainingAttempts));
        }

        // Đăng nhập thành công -> reset failed attempts
        account.setFailedAttempts(0);
        account.setLockUntil(null);
        return issueSessionTokens(account, request.isRememberMe(), clientIp, userAgent, servletResponse);
    }

    @Override
    @Transactional(noRollbackFor = AppException.class)
    public GoogleLoginResult loginWithGoogle(GoogleLoginRequest request, String clientIp, String userAgent, HttpServletResponse response) {
        GoogleIdentityClaims claims = googleCredentialVerifier.verify(request.getCredential());
        Account account = accountIdentityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, claims.getSubject())
                .map(AccountIdentity::getAccount).orElse(null);
        if (account == null) {
            var emailMatches = accountRepository.findAllByEmailIgnoreCase(claims.getEmail());
            if (emailMatches.size() > 1) throw new AppException(ErrorCode.INVALID_CREDENTIALS);
            account = emailMatches.stream().findFirst().orElse(null);
            if (account == null) {
                Role role = roleRepository.findByRoleCode(RoleType.USER).orElseThrow(() -> new IllegalStateException("USER role is not configured"));
                try {
                    account = accountRepository.saveAndFlush(Account.builder().email(claims.getEmail()).role(role).statusAccount(AccountStatus.ACTIVE).build());
                    userProfileRepository.save(UserProfile.builder().account(account)
                            .fullName(StringUtils.hasText(claims.getFullName()) ? claims.getFullName() : claims.getEmail())
                            .avatarUrl(claims.getPictureUrl()).build());
                    accountIdentityRepository.saveAndFlush(AccountIdentity.builder().account(account).provider(IdentityProvider.GOOGLE)
                            .providerSubject(claims.getSubject()).build());
                } catch (DataIntegrityViolationException conflict) {
                    throw new AppException(ErrorCode.INVALID_CREDENTIALS);
                }
            } else {
                if (account.isDeleted() || account.getStatusAccount() != AccountStatus.ACTIVE) throw new AppException(ErrorCode.INVALID_CREDENTIALS);
                return googleAccountLinkService.createChallenge(account, claims);
            }
        }
        if (account.isDeleted() || account.getStatusAccount() != AccountStatus.ACTIVE) throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        AuthResponse auth = issueSessionTokens(account, request.isRememberMe(), clientIp, userAgent, response);
        return GoogleLoginResult.builder().state(GoogleLoginResult.State.AUTHENTICATED).user(auth.getUser()).build();
    }

    @Override
    @Transactional
    public AuthResponse verifyGoogleLink(GoogleLinkVerificationRequest request, String clientIp, String userAgent, HttpServletResponse response) {
        Account account = googleAccountLinkService.verifyAndLink(request.getChallengeId(), request.getOtp());
        return issueSessionTokens(account, request.isRememberMe(), clientIp, userAgent, response);
    }

    @Override
    @Transactional
    public AuthResponse issueSessionTokens(Account account, boolean rememberMe, String clientIp, String userAgent, HttpServletResponse response) {
        account.setLastLoginAt(LocalDateTime.now());
        account.setLastLoginIp(clientIp);
        accountRepository.saveAndFlush(account);
        String refreshToken = tokenProvider.generateRefreshToken(account.getId(), rememberMe);
        String refreshTokenJti = tokenProvider.extractTokenId(refreshToken);
        long refreshTtl = rememberMe ? tokenProvider.getRememberMeRefreshTokenExpirationInMs() : tokenProvider.getRefreshTokenExpirationInMs();
        tokenBlacklistService.saveRefreshToken(account.getEmail(), refreshTokenJti, refreshTtl);
        AccountSession session = AccountSession.builder().account(account).refreshTokenHash(SecurityUtils.hashSha256(refreshToken))
                .deviceName(userAgent != null ? (userAgent.length() > 100 ? userAgent.substring(0, 100) : userAgent) : "Unknown")
                .ipAddress(clientIp != null ? clientIp : "127.0.0.1").lastActiveAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusSeconds(refreshTtl / 1000)).isRevoked(false).build();
        accountSessionRepository.saveAndFlush(session);
        String accessToken = tokenProvider.generateAccessToken(account.getId(), account.getEmail(), account.getRole().getRoleCode(),
                tokenBlacklistService.getAccountAccessTokenVersion(account.getId()), session.getId());
        UserProfile profile = userProfileRepository.findById(account.getId()).orElse(null);
        StudentProfile studentProfile = studentProfileRepository.findById(account.getId()).orElse(null);
        AuthResponse auth = AuthResponse.builder().accessToken(accessToken).refreshToken(refreshToken).tokenType("Bearer")
                .user(authMapper.toUserInfoResponse(account, profile, studentProfile)).build();
        writeAuthenticationCookies(response, auth, rememberMe);
        return auth;
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request, String clientIp, String userAgent,
                                     HttpServletResponse servletResponse) {
        String oldRefreshToken = request.getRefreshToken();

        // BƯỚC 1: Validate chữ ký và claims của Refresh Token
        Claims claims = tokenProvider.extractClaims(oldRefreshToken);
        if (claims == null || !"REFRESH".equalsIgnoreCase(claims.get("tokenType", String.class))) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }

        Long userIdFromToken = parseUserIdSubject(claims.getSubject());
        if (userIdFromToken == null) {
            // Existing refresh tokens use email as sub; require a fresh sign-in after this token format change.
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
        String oldRefreshTokenJti = claims.getId();
        if (!StringUtils.hasText(oldRefreshTokenJti)) {
            throw new AppException(ErrorCode.TOKEN_INVALID);
        }
        boolean rememberMe = claims.getIssuedAt() != null && claims.getExpiration() != null
                && claims.getExpiration().getTime() - claims.getIssuedAt().getTime()
                > tokenProvider.getRefreshTokenExpirationInMs();

        String oldHash = SecurityUtils.hashSha256(oldRefreshToken);
        AccountSession oldSession = accountSessionRepository.findByRefreshTokenHashAndIsRevokedFalse(oldHash)
                .filter(session -> session.getAccount().getId().equals(userIdFromToken))
                .orElseThrow(() -> new AppException(ErrorCode.TOKEN_EXPIRED));

        // BƯỚC 2: Kiểm tra nguồn tin cậy trên Redis
        String emailFromRedis = tokenBlacklistService.getRefreshTokenEmail(oldRefreshTokenJti);
        if (emailFromRedis == null) {
            log.warn("Refresh token replay attack or expired token detected for userId {}", userIdFromToken);
            throw new AppException(ErrorCode.TOKEN_EXPIRED);
        }

        Account account = accountRepository.findById(userIdFromToken)
                .filter(candidate -> candidate.getEmail().equalsIgnoreCase(emailFromRedis))
                .orElseThrow(() -> new AppException(ErrorCode.TOKEN_EXPIRED));

        // BƯỚC 3: Xóa token cũ ngay lập tức (Refresh Token Rotation)
        tokenBlacklistService.deleteRefreshToken(oldRefreshTokenJti);

        oldSession.setRevoked(true);
        accountSessionRepository.save(oldSession);
        tokenBlacklistService.revokeSessionAccess(oldSession.getId(), tokenProvider.getAccessTokenExpirationInMs());

        // BƯỚC 4: Cấp cặp token mới
        if (account.getStatusAccount() != AccountStatus.ACTIVE) {
            throw new AppException(ErrorCode.ACCOUNT_BANNED);
        }

        String newRefreshToken = tokenProvider.generateRefreshToken(account.getId(), rememberMe);
        String newRefreshTokenJti = tokenProvider.extractTokenId(newRefreshToken);
        long refreshTtl = rememberMe
                ? tokenProvider.getRememberMeRefreshTokenExpirationInMs()
                : tokenProvider.getRefreshTokenExpirationInMs();

        tokenBlacklistService.saveRefreshToken(account.getEmail(), newRefreshTokenJti, refreshTtl);

        String newHash = SecurityUtils.hashSha256(newRefreshToken);
        AccountSession newSession = AccountSession.builder()
                .account(account)
                .refreshTokenHash(newHash)
                .deviceName(userAgent != null ? (userAgent.length() > 100 ? userAgent.substring(0, 100) : userAgent) : "Unknown")
                .ipAddress(clientIp != null ? clientIp : "127.0.0.1")
                .lastActiveAt(LocalDateTime.now())
                .expiresAt(LocalDateTime.now().plusSeconds(refreshTtl / 1000))
                .isRevoked(false)
                .build();
        accountSessionRepository.saveAndFlush(newSession);
        String newAccessToken = tokenProvider.generateAccessToken(
                account.getId(),
                account.getEmail(),
                account.getRole().getRoleCode(),
                tokenBlacklistService.getAccountAccessTokenVersion(account.getId()),
                newSession.getId()
        );

        UserProfile profile = userProfileRepository.findById(account.getId()).orElse(null);
        StudentProfile studentProfile = studentProfileRepository.findById(account.getId()).orElse(null);
        UserInfoResponse userInfo = authMapper.toUserInfoResponse(account, profile, studentProfile);

        AuthResponse authResponse = AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .user(userInfo)
                .build();
        writeAuthenticationCookies(servletResponse, authResponse, rememberMe);
        return authResponse;
    }

    @Override
    @Transactional
    public void logout(String accessToken, String refreshToken, HttpServletResponse servletResponse) {
        try {
        // 1. Đưa Access Token vào Redis blacklist với thời gian sống còn lại
        if (StringUtils.hasText(accessToken)) {
            Claims accessClaims = tokenProvider.extractClaims(accessToken);
            String jti = accessClaims != null ? accessClaims.getId() : null;
            long remainingTtl = tokenProvider.getRemainingTtl(accessClaims);
            if (StringUtils.hasText(jti) && remainingTtl > 0) {
                tokenBlacklistService.blacklistAccessToken(jti, remainingTtl);
                log.info("Blacklisted Access Token JTI on logout with remaining TTL {}ms", remainingTtl);
            }
        }

        // 2. Xóa Refresh Token trên Redis và đánh dấu thu hồi trong DB session
        if (StringUtils.hasText(refreshToken)) {
            String refreshTokenJti = tokenProvider.extractTokenId(refreshToken);
            if (StringUtils.hasText(refreshTokenJti)) {
                tokenBlacklistService.deleteRefreshToken(refreshTokenJti);
            }
            String refreshHash = SecurityUtils.hashSha256(refreshToken);
            accountSessionRepository.findByRefreshTokenHashAndIsRevokedFalse(refreshHash)
                    .ifPresent(session -> {
                        session.setRevoked(true);
                        accountSessionRepository.save(session);
                        tokenBlacklistService.revokeSessionAccess(session.getId(), tokenProvider.getAccessTokenExpirationInMs());
                    });
            log.info("Revoked refresh token on logout");
        }
        } finally {
            clearAuthenticationCookies(servletResponse);
        }
    }

    private void writeAuthenticationCookies(HttpServletResponse response, AuthResponse auth, boolean rememberMe) {
        Duration accessMaxAge = rememberMe ? Duration.ofMillis(tokenProvider.getAccessTokenExpirationInMs()) : null;
        Duration refreshMaxAge = rememberMe
                ? Duration.ofMillis(tokenProvider.getRememberMeRefreshTokenExpirationInMs())
                : null;
        writeCookie(response, AuthCookieFactory.ACCESS_COOKIE, auth.getAccessToken(), accessMaxAge);
        writeCookie(response, AuthCookieFactory.REFRESH_COOKIE, auth.getRefreshToken(), refreshMaxAge);
    }

    private void writeCookie(HttpServletResponse response, String name, String value, Duration maxAge) {
        ResponseCookie cookie = AuthCookieFactory.create(name, value, maxAge, authCookieSecure);
        response.addHeader("Set-Cookie", cookie.toString());
    }

    private void clearAuthenticationCookies(HttpServletResponse response) {
        response.addHeader("Set-Cookie", AuthCookieFactory.expire(AuthCookieFactory.ACCESS_COOKIE, authCookieSecure).toString());
        response.addHeader("Set-Cookie", AuthCookieFactory.expire(AuthCookieFactory.REFRESH_COOKIE, authCookieSecure).toString());
    }

    private Long parseUserIdSubject(String subject) {
        if (!StringUtils.hasText(subject)) return null;
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND, MessageUtils.getMessage("auth.account_not_found_email")));

        // Vô hiệu hóa mọi token đặt lại mật khẩu cũ chưa sử dụng của tài khoản
        passwordResetTokenRepository.invalidateActiveTokensByAccount(account);

        String token = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(15);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .account(account)
                .token(token)
                .expiresAt(expiresAt)
                .isUsed(false)
                .build();
        passwordResetTokenRepository.save(resetToken);

        UserProfile profile = userProfileRepository.findById(account.getId()).orElse(null);
        String fullName = profile != null ? profile.getFullName() : "Học viên";
        String resetLink = baseUrl + "/auth/reset-password?token=" + token;

        Locale locale = LocaleContextHolder.getLocale();
        emailService.sendResetPasswordEmail(email, fullName, resetLink, locale);
        log.info("Issued password reset token for email {}", email);
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new AppException(ErrorCode.PASSWORDS_DO_NOT_MATCH);
        }

        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenAndIsUsedFalse(request.getToken().trim())
                .orElseThrow(() -> new AppException(ErrorCode.RESET_TOKEN_INVALID));

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new AppException(ErrorCode.RESET_TOKEN_EXPIRED);
        }

        Account account = resetToken.getAccount();
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        accountRepository.save(account);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        log.info("Successfully reset password for account id={}", account.getId());
    }

    @Override
    public UserInfoResponse getCurrentUser(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        UserProfile profile = userProfileRepository.findById(accountId).orElse(null);
        StudentProfile studentProfile = studentProfileRepository.findById(accountId).orElse(null);

        return authMapper.toUserInfoResponse(account, profile, studentProfile);
    }
}

