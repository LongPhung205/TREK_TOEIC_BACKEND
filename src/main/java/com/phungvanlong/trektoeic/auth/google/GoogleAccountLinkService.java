package com.phungvanlong.trektoeic.auth.google;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountIdentity;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.IdentityProvider;
import com.phungvanlong.trektoeic.account.repository.AccountIdentityRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.auth.dto.response.GoogleLoginResult;
import com.phungvanlong.trektoeic.auth.service.EmailService;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.i18n.LocaleContextHolder;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GoogleAccountLinkService {
    private static final String KEY_PREFIX = "auth:google:link:";
    private static final Duration TTL = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 5;

    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final AccountIdentityRepository accountIdentityRepository;
    private final GoogleLinkAttemptCounter attemptCounter;
    private final SecureRandom secureRandom = new SecureRandom();

    public GoogleLoginResult createChallenge(Account account, GoogleIdentityClaims claims) {
        String challengeId = UUID.randomUUID().toString();
        String otp = String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
        GoogleLinkChallenge challenge = GoogleLinkChallenge.builder()
                .accountId(account.getId())
                .subject(claims.getSubject())
                .email(claims.getEmail())
                .fullName(claims.getFullName())
                .pictureUrl(claims.getPictureUrl())
                .otpHash(passwordEncoder.encode(otp))
                .expiresAtEpochSecond(Instant.now().plus(TTL).getEpochSecond())
                .build();
        redisTemplate.opsForValue().set(KEY_PREFIX + challengeId, serialize(challenge), TTL);
        UserProfile profile = userProfileRepository.findById(account.getId()).orElse(null);
        emailService.sendGoogleAccountLinkOtp(account.getEmail(),
                profile == null ? account.getEmail() : profile.getFullName(), otp, LocaleContextHolder.getLocale());
        return GoogleLoginResult.builder().state(GoogleLoginResult.State.LINK_REQUIRED)
                .challengeId(challengeId).maskedEmail(maskEmail(account.getEmail())).build();
    }

    @Transactional
    public Account verifyAndLink(String challengeId, String otp) {
        String key = KEY_PREFIX + challengeId;
        Object raw = redisTemplate.opsForValue().get(key);
        if (raw == null) throw new AppException(ErrorCode.OTP_EXPIRED);
        GoogleLinkChallenge challenge = deserialize(raw.toString());
        Instant expiresAt = Instant.ofEpochSecond(challenge.getExpiresAtEpochSecond());
        if (!expiresAt.isAfter(Instant.now())) {
            redisTemplate.delete(key);
            throw new AppException(ErrorCode.OTP_EXPIRED);
        }
        Duration remaining = Duration.between(Instant.now(), expiresAt);
        long attempts = attemptCounter.consume(challengeId, remaining);
        if (attempts > MAX_ATTEMPTS) {
            redisTemplate.delete(key);
            attemptCounter.clear(challengeId);
            throw new AppException(ErrorCode.OTP_INVALID);
        }
        if (!passwordEncoder.matches(otp, challenge.getOtpHash())) {
            if (attempts >= MAX_ATTEMPTS || remaining.isNegative() || remaining.isZero()) {
                redisTemplate.delete(key);
                attemptCounter.clear(challengeId);
            }
            throw new AppException(ErrorCode.OTP_INVALID);
        }

        Account account = accountRepository.findById(challenge.getAccountId())
                .filter(candidate -> !candidate.isDeleted() && candidate.getStatusAccount() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_CREDENTIALS));
        if (accountIdentityRepository.existsByAccountIdAndProvider(account.getId(), IdentityProvider.GOOGLE)
                || accountIdentityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, challenge.getSubject()).isPresent()) {
            redisTemplate.delete(key);
            attemptCounter.clear(challengeId);
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }
        accountIdentityRepository.save(AccountIdentity.builder().account(account)
                .provider(IdentityProvider.GOOGLE).providerSubject(challenge.getSubject()).build());
        redisTemplate.delete(key);
        attemptCounter.clear(challengeId);
        return account;
    }

    private String serialize(GoogleLinkChallenge challenge) {
        try { return objectMapper.writeValueAsString(challenge); }
        catch (Exception ex) { throw new IllegalStateException("Unable to store Google account link challenge", ex); }
    }

    private GoogleLinkChallenge deserialize(String raw) {
        try { return objectMapper.readValue(raw, GoogleLinkChallenge.class); }
        catch (Exception ex) { throw new AppException(ErrorCode.OTP_EXPIRED); }
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) return "***" + email.substring(Math.max(0, at));
        return email.substring(0, 2) + "***" + email.substring(at);
    }
}
