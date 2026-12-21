package com.phungvanlong.trektoeic.webauthn;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.yubico.webauthn.*;
import com.yubico.webauthn.data.*;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import com.yubico.webauthn.data.PublicKeyCredentialRequestOptions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.entity.UserProfile;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.webauthn.dto.request.UpdateWebAuthnCredentialRequest;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnChallenge;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import com.phungvanlong.trektoeic.webauthn.repository.WebAuthnChallengeRepository;
import com.phungvanlong.trektoeic.webauthn.repository.WebAuthnCredentialRepository;
import com.phungvanlong.trektoeic.webauthn.service.impl.WebAuthnServiceImpl;
import com.phungvanlong.trektoeic.webauthn.mapper.WebAuthnMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class WebAuthnServiceTest {

    @Mock
    private RelyingParty relyingParty;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private WebAuthnCredentialRepository credentialRepository;

    @Mock
    private WebAuthnChallengeRepository challengeRepository;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @Spy
    private WebAuthnMapper webAuthnMapper = org.mapstruct.factory.Mappers.getMapper(WebAuthnMapper.class);

    @InjectMocks
    private WebAuthnServiceImpl webAuthnService;

    private Account mockAccount;
    private WebAuthnCredential mockCredential;

    @BeforeEach
    void setUp() {
        UserProfile profile = UserProfile.builder()
                .accountId(10L)
                .fullName("Teacher Nguyen")
                .build();

        mockAccount = Account.builder()
                .id(10L)
                .email("teacher@trektoeic.com")
                .userProfile(profile)
                .build();

        mockCredential = WebAuthnCredential.builder()
                .id(100L)
                .user(mockAccount)
                .credentialId("test-cred-id-123".getBytes())
                .publicKeyCose("mock-cose-key".getBytes())
                .userHandle(new byte[]{10})
                .signatureCount(0L)
                .credentialNickname("Teacher MacBook Pro")
                .transports("internal")
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .lastUsedAt(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("startRegistration - Successfully generates creation options and stores in Redis")
    void testStartRegistration_Success() throws Exception {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(mockAccount));
        when(credentialRepository.countByUserIdAndIsActiveTrue(10L)).thenReturn(1L);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        PublicKeyCredentialCreationOptions creationOptions = mock(PublicKeyCredentialCreationOptions.class);
        when(creationOptions.getChallenge()).thenReturn(new ByteArray(new byte[]{1, 2, 3, 4}));
        when(creationOptions.toJson()).thenReturn("{\"challenge\":\"mock-challenge\"}");
        when(creationOptions.toCredentialsCreateJson()).thenReturn("{\"publicKey\":{\"challenge\":\"mock-challenge\"}}");
        when(relyingParty.startRegistration(any())).thenReturn(creationOptions);

        String resultJson = webAuthnService.startRegistration(10L, "MacBook TouchID");

        assertNotNull(resultJson);
        assertTrue(resultJson.contains("publicKey"));
        verify(valueOperations).set(eq("webauthn:reg:10"), eq("{\"challenge\":\"mock-challenge\"}"), any(Duration.class));
        verify(challengeRepository).save(any(WebAuthnChallenge.class));
    }

    @Test
    @DisplayName("startRegistration - Throws WEBAUTHN_MAX_CREDENTIALS_REACHED when user reached 3 credentials")
    void testStartRegistration_ExceedsLimit() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(mockAccount));
        when(credentialRepository.countByUserIdAndIsActiveTrue(10L)).thenReturn(3L);

        AppException ex = assertThrows(AppException.class, () ->
                webAuthnService.startRegistration(10L, "Another device")
        );

        assertEquals(ErrorCode.WEBAUTHN_MAX_CREDENTIALS_REACHED, ex.getErrorCode());
        verifyNoInteractions(relyingParty);
    }

    @Test
    @DisplayName("finishRegistration - Throws WEBAUTHN_CHALLENGE_NOT_FOUND when Redis key expired")
    void testFinishRegistration_ChallengeExpired() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(mockAccount));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("webauthn:reg:10")).thenReturn(null);

        AppException ex = assertThrows(AppException.class, () ->
                webAuthnService.finishRegistration(10L, "Device", "{}")
        );

        assertEquals(ErrorCode.WEBAUTHN_CHALLENGE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("startAssertion - Throws WEBAUTHN_CREDENTIAL_NOT_FOUND when user has no active passkeys")
    void testStartAssertion_NoActiveCredentials() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(mockAccount));
        when(credentialRepository.findByUserIdAndIsActiveTrue(10L)).thenReturn(Collections.emptyList());

        AppException ex = assertThrows(AppException.class, () ->
                webAuthnService.startAssertion(10L, 99L)
        );

        assertEquals(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("startAssertion - Successfully generates assertion options and stores in Redis")
    void testStartAssertion_Success() throws Exception {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(mockAccount));
        when(credentialRepository.findByUserIdAndIsActiveTrue(10L)).thenReturn(List.of(mockCredential));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        AssertionRequest assertionRequest = mock(AssertionRequest.class);
        PublicKeyCredentialRequestOptions requestOptions = mock(PublicKeyCredentialRequestOptions.class);
        when(assertionRequest.getPublicKeyCredentialRequestOptions()).thenReturn(requestOptions);
        when(requestOptions.getChallenge()).thenReturn(new ByteArray(new byte[]{5, 6, 7, 8}));
        when(assertionRequest.toJson()).thenReturn("{\"assertionChallenge\":\"abc\"}");
        when(assertionRequest.toCredentialsGetJson()).thenReturn("{\"publicKey\":{\"challenge\":\"abc\"}}");
        when(relyingParty.startAssertion(any())).thenReturn(assertionRequest);

        String resultJson = webAuthnService.startAssertion(10L, 99L);

        assertNotNull(resultJson);
        assertTrue(resultJson.contains("publicKey"));
        verify(valueOperations).set(eq("webauthn:assert:10"), eq("{\"assertionChallenge\":\"abc\"}"), any(Duration.class));
        verify(challengeRepository).save(any(WebAuthnChallenge.class));
    }

    @Test
    @DisplayName("finishAssertion - Throws WEBAUTHN_CHALLENGE_NOT_FOUND when challenge not in Redis")
    void testFinishAssertion_ChallengeNotFound() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(mockAccount));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("webauthn:assert:10")).thenReturn(null);

        AppException ex = assertThrows(AppException.class, () ->
                webAuthnService.finishAssertion(10L, "{}")
        );

        assertEquals(ErrorCode.WEBAUTHN_CHALLENGE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("revokeOwnCredential - Successfully deactivates passkey when owned by teacher")
    void testRevokeOwnCredential_Success() {
        when(credentialRepository.findById(100L)).thenReturn(Optional.of(mockCredential));

        webAuthnService.revokeOwnCredential(10L, 100L);

        assertFalse(mockCredential.isActive());
        verify(credentialRepository).save(mockCredential);
    }

    @Test
    @DisplayName("revokeOwnCredential - Throws ACCESS_DENIED when passkey belongs to another teacher")
    void testRevokeOwnCredential_AccessDenied() {
        when(credentialRepository.findById(100L)).thenReturn(Optional.of(mockCredential));

        AppException ex = assertThrows(AppException.class, () ->
                webAuthnService.revokeOwnCredential(999L, 100L) // different user
        );

        assertEquals(ErrorCode.ACCESS_DENIED, ex.getErrorCode());
        assertTrue(mockCredential.isActive());
        verify(credentialRepository, never()).save(any());
    }

    @Test
    @DisplayName("lockCredentialByAdmin - Toggles active status of credential")
    void testLockCredentialByAdmin_TogglesStatus() {
        when(credentialRepository.findById(100L)).thenReturn(Optional.of(mockCredential));

        // Currently active=true -> should toggle to false
        webAuthnService.lockCredentialByAdmin(100L);
        assertFalse(mockCredential.isActive());
        verify(credentialRepository).save(mockCredential);

        // Toggle again -> should toggle to true
        webAuthnService.lockCredentialByAdmin(100L);
        assertTrue(mockCredential.isActive());
    }

    @Test
    @DisplayName("updateCredentialByAdmin - Updates nickname and active state")
    void testUpdateCredentialByAdmin_Success() {
        when(credentialRepository.findById(100L)).thenReturn(Optional.of(mockCredential));
        when(credentialRepository.save(any(WebAuthnCredential.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateWebAuthnCredentialRequest req = UpdateWebAuthnCredentialRequest.builder()
                .credentialNickname("Teacher Office Windows Hello")
                .isActive(true)
                .build();

        WebAuthnCredentialResponse resp = webAuthnService.updateCredentialByAdmin(100L, req);

        assertNotNull(resp);
        assertEquals("Teacher Office Windows Hello", resp.getCredentialNickname());
        assertTrue(resp.getActive());
    }

    @Test
    @DisplayName("revokeCredentialByAdmin - Permanently removes credential from repository")
    void testRevokeCredentialByAdmin_Success() {
        when(credentialRepository.findById(100L)).thenReturn(Optional.of(mockCredential));

        webAuthnService.revokeCredentialByAdmin(100L);

        verify(credentialRepository).delete(mockCredential);
    }
}
