package com.phungvanlong.trektoeic.auth.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountIdentity;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.IdentityProvider;
import com.phungvanlong.trektoeic.account.repository.AccountIdentityRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.auth.dto.response.GoogleLoginResult;
import com.phungvanlong.trektoeic.auth.google.GoogleAccountLinkService;
import com.phungvanlong.trektoeic.auth.google.GoogleLinkAttemptCounter;
import com.phungvanlong.trektoeic.auth.google.GoogleIdentityClaims;
import com.phungvanlong.trektoeic.auth.google.GoogleLinkChallenge;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleAccountLinkServiceTest {
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> values;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EmailService emailService;
    @Mock private AccountRepository accountRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private AccountIdentityRepository identityRepository;
    @Mock private GoogleLinkAttemptCounter attemptCounter;

    private GoogleAccountLinkService service;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(values);
        service = new GoogleAccountLinkService(redisTemplate, mapper, passwordEncoder, emailService,
                accountRepository, userProfileRepository, identityRepository, attemptCounter);
    }

    @Test
    void sendsOtpAndDoesNotLinkBeforeVerification() {
        Account account = activeAccount();
        when(userProfileRepository.findById(5L)).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-otp");

        GoogleLoginResult result = service.createChallenge(account, claims());

        assertEquals(GoogleLoginResult.State.LINK_REQUIRED, result.getState());
        verify(emailService).sendGoogleAccountLinkOtp(eq(account.getEmail()), anyString(), anyString(), any());
        verify(identityRepository, never()).save(any());
    }

    @Test
    void rejectsWrongOtpAndIncrementsAttemptCount() throws Exception {
        GoogleLinkChallenge challenge = challenge(0, Instant.now().plusSeconds(120));
        when(values.get("auth:google:link:challenge-id")).thenReturn(mapper.writeValueAsString(challenge));
        when(attemptCounter.consume(eq("challenge-id"), any(java.time.Duration.class))).thenReturn(1L);
        when(passwordEncoder.matches("000000", "hashed-otp")).thenReturn(false);

        AppException error = assertThrows(AppException.class, () -> service.verifyAndLink("challenge-id", "000000"));

        assertEquals(ErrorCode.OTP_INVALID, error.getErrorCode());
        verify(attemptCounter).consume(eq("challenge-id"), any(java.time.Duration.class));
        verify(values, never()).set(eq("auth:google:link:challenge-id"), anyString(), any(java.time.Duration.class));
        verify(identityRepository, never()).save(any());
    }

    @Test
    void rejectsExpiredChallenge() throws Exception {
        when(values.get("auth:google:link:challenge-id"))
                .thenReturn(mapper.writeValueAsString(challenge(0, Instant.now().minusSeconds(1))));

        AppException error = assertThrows(AppException.class, () -> service.verifyAndLink("challenge-id", "123456"));

        assertEquals(ErrorCode.OTP_EXPIRED, error.getErrorCode());
        verify(redisTemplate).delete("auth:google:link:challenge-id");
        verify(identityRepository, never()).save(any());
    }

    @Test
    void verifiesOtpOnceAndPersistsGoogleIdentity() throws Exception {
        Account account = activeAccount();
        when(values.get("auth:google:link:challenge-id"))
                .thenReturn(mapper.writeValueAsString(challenge(0, Instant.now().plusSeconds(120))));
        when(attemptCounter.consume(eq("challenge-id"), any(java.time.Duration.class))).thenReturn(1L);
        when(passwordEncoder.matches("123456", "hashed-otp")).thenReturn(true);
        when(accountRepository.findById(5L)).thenReturn(Optional.of(account));
        when(identityRepository.existsByAccountIdAndProvider(5L, IdentityProvider.GOOGLE)).thenReturn(false);
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.empty());

        Account linked = service.verifyAndLink("challenge-id", "123456");

        assertEquals(5L, linked.getId());
        verify(identityRepository).save(any(AccountIdentity.class));
        verify(redisTemplate).delete("auth:google:link:challenge-id");
    }

    @Test
    void rejectsOtpWhenAtomicAttemptCounterHasExceededLimit() throws Exception {
        when(values.get("auth:google:link:challenge-id"))
                .thenReturn(mapper.writeValueAsString(challenge(0, Instant.now().plusSeconds(120))));
        when(attemptCounter.consume(eq("challenge-id"), any(java.time.Duration.class))).thenReturn(6L);

        AppException error = assertThrows(AppException.class, () -> service.verifyAndLink("challenge-id", "123456"));

        assertEquals(ErrorCode.OTP_INVALID, error.getErrorCode());
        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(redisTemplate).delete("auth:google:link:challenge-id");
        verify(attemptCounter).clear("challenge-id");
    }

    @Test
    void rejectsReplayAfterOtpIsConsumed() throws Exception {
        Account account = activeAccount();
        String rawChallenge = mapper.writeValueAsString(challenge(0, Instant.now().plusSeconds(120)));
        when(values.get("auth:google:link:challenge-id")).thenReturn(rawChallenge, null);
        when(attemptCounter.consume(eq("challenge-id"), any(java.time.Duration.class))).thenReturn(1L);
        when(passwordEncoder.matches("123456", "hashed-otp")).thenReturn(true);
        when(accountRepository.findById(5L)).thenReturn(Optional.of(account));
        when(identityRepository.existsByAccountIdAndProvider(5L, IdentityProvider.GOOGLE)).thenReturn(false);
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.empty());

        service.verifyAndLink("challenge-id", "123456");
        AppException replay = assertThrows(AppException.class, () -> service.verifyAndLink("challenge-id", "123456"));

        assertEquals(ErrorCode.OTP_EXPIRED, replay.getErrorCode());
        verify(identityRepository).save(any(AccountIdentity.class));
    }

    private Account activeAccount() {
        return Account.builder().id(5L).email("existing@example.com").statusAccount(AccountStatus.ACTIVE).build();
    }

    private GoogleIdentityClaims claims() {
        return GoogleIdentityClaims.builder().subject("google-sub").email("existing@example.com")
                .emailVerified(true).fullName("Existing User").build();
    }

    private GoogleLinkChallenge challenge(int attempts, Instant expiry) {
        return GoogleLinkChallenge.builder().accountId(5L).subject("google-sub").email("existing@example.com")
                .fullName("Existing User").otpHash("hashed-otp").expiresAtEpochSecond(expiry.getEpochSecond())
                .attempts(attempts).build();
    }
}
