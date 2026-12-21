package com.phungvanlong.trektoeic.auth.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.AccountIdentity;
import com.phungvanlong.trektoeic.account.entity.Role;
import com.phungvanlong.trektoeic.account.enums.AccountStatus;
import com.phungvanlong.trektoeic.account.enums.IdentityProvider;
import com.phungvanlong.trektoeic.account.enums.RoleType;
import com.phungvanlong.trektoeic.account.repository.AccountIdentityRepository;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.account.repository.RoleRepository;
import com.phungvanlong.trektoeic.account.repository.StudentProfileRepository;
import com.phungvanlong.trektoeic.account.repository.UserProfileRepository;
import com.phungvanlong.trektoeic.auth.dto.request.GoogleLoginRequest;
import com.phungvanlong.trektoeic.auth.dto.response.AuthResponse;
import com.phungvanlong.trektoeic.auth.dto.response.GoogleLoginResult;
import com.phungvanlong.trektoeic.auth.dto.response.UserInfoResponse;
import com.phungvanlong.trektoeic.auth.entity.AccountSession;
import com.phungvanlong.trektoeic.auth.google.GoogleAccountLinkService;
import com.phungvanlong.trektoeic.auth.google.GoogleCredentialVerifier;
import com.phungvanlong.trektoeic.auth.google.GoogleIdentityClaims;
import com.phungvanlong.trektoeic.auth.mapper.AuthMapper;
import com.phungvanlong.trektoeic.auth.repository.AccountSessionRepository;
import com.phungvanlong.trektoeic.auth.repository.PasswordResetTokenRepository;
import com.phungvanlong.trektoeic.auth.service.impl.AuthServiceImpl;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.security.jwt.JwtTokenProvider;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceGoogleLoginTest {
    @Mock private AccountRepository accountRepository;
    @Mock private AccountIdentityRepository identityRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserProfileRepository profileRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private AccountSessionRepository sessionRepository;
    @Mock private OtpService otpService;
    @Mock private EmailService emailService;
    @Mock private TokenBlacklistService tokenBlacklistService;
    @Mock private JwtTokenProvider tokenProvider;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthMapper authMapper;
    @Mock private GoogleCredentialVerifier credentialVerifier;
    @Mock private GoogleAccountLinkService linkService;
    @Mock private HttpServletResponse servletResponse;
    @InjectMocks private AuthServiceImpl authService;

    private final GoogleIdentityClaims claims = GoogleIdentityClaims.builder().subject("google-sub")
            .email("google@example.com").emailVerified(true).fullName("Google User").build();

    @BeforeEach
    void setUp() {
        when(credentialVerifier.verify("google-id-token")).thenReturn(claims);
    }

    @Test
    void usesProviderSubjectBeforeEmailLookup() {
        Account account = activeAccount(4L, "google@example.com");
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.of(AccountIdentity.builder().account(account).build()));
        prepareSession(account);

        GoogleLoginResult result = authService.loginWithGoogle(request(), "127.0.0.1", "Chrome", servletResponse);

        assertEquals(GoogleLoginResult.State.AUTHENTICATED, result.getState());
        verify(accountRepository, never()).findAllByEmailIgnoreCase(anyString());
        verify(tokenProvider).generateAccessToken(4L, "google@example.com", RoleType.USER, 0L);
        ArgumentCaptor<String> cookies = ArgumentCaptor.forClass(String.class);
        verify(servletResponse, times(2)).addHeader(eq("Set-Cookie"), cookies.capture());
        assertEquals(2, cookies.getAllValues().stream().filter(cookie -> cookie.contains("HttpOnly") && cookie.contains("SameSite=Lax")).count());
    }

    @Test
    void createsActivePasswordlessUserForNewVerifiedEmail() {
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.empty());
        when(accountRepository.findAllByEmailIgnoreCase("google@example.com")).thenReturn(List.of());
        when(roleRepository.findByRoleCode(RoleType.USER)).thenReturn(Optional.of(Role.builder().id(1)
                .roleCode(RoleType.USER).roleName("User").build()));
        when(accountRepository.saveAndFlush(any(Account.class))).thenAnswer(invocation -> {
            Account saved = invocation.getArgument(0);
            if (saved.getId() == null) saved.setId(8L);
            return saved;
        });
        when(profileRepository.findById(8L)).thenReturn(Optional.empty());
        when(tokenProvider.generateAccessToken(8L, "google@example.com", RoleType.USER, 0L)).thenReturn("access-token");
        when(tokenProvider.generateRefreshToken(8L, false)).thenReturn("refresh-token");
        when(tokenProvider.getRefreshTokenExpirationInMs()).thenReturn(60000L);
        when(authMapper.toUserInfoResponse(any(), any(), any())).thenReturn(UserInfoResponse.builder()
                .id(8L).email("google@example.com").role(RoleType.USER).fullName("Google User").build());

        GoogleLoginResult result = authService.loginWithGoogle(request(), "127.0.0.1", "Chrome", servletResponse);

        assertEquals(GoogleLoginResult.State.AUTHENTICATED, result.getState());
        ArgumentCaptor<Account> accountCaptor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository, org.mockito.Mockito.times(2)).saveAndFlush(accountCaptor.capture());
        assertNull(accountCaptor.getAllValues().get(0).getPasswordHash());
        assertNull(accountCaptor.getAllValues().get(0).getPhoneNumber());
        verify(profileRepository).save(any());
        verify(identityRepository).saveAndFlush(any(AccountIdentity.class));
    }

    @Test
    void returnsLinkRequiredForExistingEmailWithoutIssuingSession() {
        Account existing = activeAccount(9L, "google@example.com");
        GoogleLoginResult challenge = GoogleLoginResult.builder().state(GoogleLoginResult.State.LINK_REQUIRED)
                .challengeId("opaque-challenge").maskedEmail("go***@example.com").build();
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.empty());
        when(accountRepository.findAllByEmailIgnoreCase("google@example.com")).thenReturn(List.of(existing));
        when(linkService.createChallenge(existing, claims)).thenReturn(challenge);

        GoogleLoginResult result = authService.loginWithGoogle(request(), "127.0.0.1", "Chrome", servletResponse);

        assertEquals(GoogleLoginResult.State.LINK_REQUIRED, result.getState());
        verify(tokenProvider, never()).generateAccessToken(any(), anyString(), any(), anyLong());
        verify(sessionRepository, never()).save(any(AccountSession.class));
        verify(servletResponse, never()).addHeader(eq("Set-Cookie"), anyString());
    }

    @Test
    void linksCaseInsensitiveExistingEmailInsteadOfCreatingAnotherAccount() {
        Account existing = activeAccount(11L, "Google@Example.com");
        GoogleLoginResult challenge = GoogleLoginResult.builder().state(GoogleLoginResult.State.LINK_REQUIRED)
                .challengeId("opaque-challenge").maskedEmail("Go***@Example.com").build();
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.empty());
        when(accountRepository.findAllByEmailIgnoreCase("google@example.com")).thenReturn(List.of(existing));
        when(linkService.createChallenge(existing, claims)).thenReturn(challenge);

        GoogleLoginResult result = authService.loginWithGoogle(request(), "127.0.0.1", "Chrome", servletResponse);

        assertEquals(GoogleLoginResult.State.LINK_REQUIRED, result.getState());
        verify(accountRepository, never()).saveAndFlush(any(Account.class));
        verify(linkService).createChallenge(existing, claims);
    }

    @Test
    void rejectsAmbiguousCaseInsensitiveEmailsInsteadOfLinkingTheWrongAccount() {
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.empty());
        when(accountRepository.findAllByEmailIgnoreCase("google@example.com")).thenReturn(List.of(
                activeAccount(11L, "Google@Example.com"), activeAccount(12L, "google@example.com")));

        AppException error = assertThrows(AppException.class,
                () -> authService.loginWithGoogle(request(), "127.0.0.1", "Chrome", servletResponse));

        assertEquals(ErrorCode.INVALID_CREDENTIALS, error.getErrorCode());
        verify(accountRepository, never()).saveAndFlush(any(Account.class));
        verify(linkService, never()).createChallenge(any(Account.class), any());
        verify(servletResponse, never()).addHeader(eq("Set-Cookie"), anyString());
    }

    @Test
    void rejectsInactiveLinkedAccountWithoutSession() {
        Account banned = activeAccount(10L, "google@example.com");
        banned.setStatusAccount(AccountStatus.BANNED);
        when(identityRepository.findByProviderAndProviderSubject(IdentityProvider.GOOGLE, "google-sub"))
                .thenReturn(Optional.of(AccountIdentity.builder().account(banned).build()));

        AppException error = assertThrows(AppException.class,
                () -> authService.loginWithGoogle(request(), "127.0.0.1", "Chrome", servletResponse));

        assertEquals(ErrorCode.INVALID_CREDENTIALS, error.getErrorCode());
        verify(sessionRepository, never()).save(any(AccountSession.class));
        verify(servletResponse, never()).addHeader(eq("Set-Cookie"), anyString());
    }

    private Account activeAccount(Long id, String email) {
        return Account.builder().id(id).email(email).role(Role.builder().roleCode(RoleType.USER).build())
                .statusAccount(AccountStatus.ACTIVE).build();
    }

    private GoogleLoginRequest request() {
        GoogleLoginRequest request = new GoogleLoginRequest();
        request.setCredential("google-id-token");
        return request;
    }

    private void prepareSession(Account account) {
        when(accountRepository.saveAndFlush(account)).thenReturn(account);
        when(tokenProvider.generateAccessToken(account.getId(), account.getEmail(), RoleType.USER, 0L)).thenReturn("access-token");
        when(tokenProvider.generateRefreshToken(account.getId(), false)).thenReturn("refresh-token");
        when(tokenProvider.getRefreshTokenExpirationInMs()).thenReturn(60000L);
        when(profileRepository.findById(account.getId())).thenReturn(Optional.empty());
        when(authMapper.toUserInfoResponse(any(), any(), any())).thenReturn(UserInfoResponse.builder()
                .id(account.getId()).email(account.getEmail()).role(RoleType.USER).fullName("Google User").build());
    }
}
