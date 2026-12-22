package com.phungvanlong.trektoeic.webauthn.service.impl;

import com.yubico.webauthn.AssertionResult;
import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.FinishAssertionOptions;
import com.yubico.webauthn.FinishRegistrationOptions;
import com.yubico.webauthn.RegistrationResult;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.StartAssertionOptions;
import com.yubico.webauthn.StartRegistrationOptions;
import com.yubico.webauthn.data.AuthenticatorAssertionResponse;
import com.yubico.webauthn.data.AuthenticatorAttestationResponse;
import com.yubico.webauthn.data.AuthenticatorSelectionCriteria;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.ClientAssertionExtensionOutputs;
import com.yubico.webauthn.data.ClientRegistrationExtensionOutputs;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import com.yubico.webauthn.data.ResidentKeyRequirement;
import com.yubico.webauthn.data.UserIdentity;
import com.yubico.webauthn.data.UserVerificationRequirement;
import java.util.List;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.webauthn.dto.request.UpdateWebAuthnCredentialRequest;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnAssertionResult;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnChallenge;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import com.phungvanlong.trektoeic.webauthn.enums.ChallengeOperationType;
import com.phungvanlong.trektoeic.webauthn.mapper.WebAuthnMapper;
import com.phungvanlong.trektoeic.webauthn.repository.WebAuthnChallengeRepository;
import com.phungvanlong.trektoeic.webauthn.repository.WebAuthnCredentialRepository;
import com.phungvanlong.trektoeic.webauthn.service.WebAuthnService;
import com.yubico.webauthn.exception.AssertionFailedException;
import com.yubico.webauthn.exception.InvalidSignatureCountException;
import com.yubico.webauthn.exception.RegistrationFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebAuthnServiceImpl implements WebAuthnService {

    private static final int MAX_CREDENTIALS_PER_TEACHER = 3;
    private static final long CHALLENGE_TTL_SECONDS = 120L;
    private static final String REDIS_REG_KEY_PREFIX = "webauthn:reg:";
    private static final String REDIS_ASSERT_KEY_PREFIX = "webauthn:assert:";

    private final RelyingParty relyingParty;
    private final AccountRepository accountRepository;
    private final WebAuthnCredentialRepository credentialRepository;
    private final WebAuthnChallengeRepository challengeRepository;
    private final WebAuthnMapper webAuthnMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    @Transactional
    public String startRegistration(Long userId, String credentialNickname) {
        Account account = findAccountOrThrow(userId);

        long activeCount = credentialRepository.countByUserIdAndIsActiveTrue(userId);
        if (activeCount >= MAX_CREDENTIALS_PER_TEACHER) {
            throw new AppException(ErrorCode.WEBAUTHN_MAX_CREDENTIALS_REACHED);
        }

        // Deterministic userHandle
        ByteBuffer buf = ByteBuffer.allocate(Long.BYTES);
        buf.putLong(account.getId());
        ByteArray userHandle = new ByteArray(buf.array());

        String displayName = (account.getUserProfile() != null && account.getUserProfile().getFullName() != null)
                ? account.getUserProfile().getFullName()
                : account.getEmail();

        UserIdentity userIdentity = UserIdentity.builder()
                .name(account.getEmail())
                .displayName(displayName)
                .id(userHandle)
                .build();

        StartRegistrationOptions startOptions = StartRegistrationOptions.builder()
                .user(userIdentity)
                .authenticatorSelection(AuthenticatorSelectionCriteria.builder()
                        .userVerification(UserVerificationRequirement.REQUIRED)
                        .residentKey(ResidentKeyRequirement.PREFERRED)
                        .build())
                .timeout(60000L)
                .build();

        PublicKeyCredentialCreationOptions creationOptions = relyingParty.startRegistration(startOptions);

        try {
            String creationOptionsJson = creationOptions.toJson();
            // Store options in Redis with TTL 120s
            redisTemplate.opsForValue().set(
                    REDIS_REG_KEY_PREFIX + userId,
                    creationOptionsJson,
                    Duration.ofSeconds(CHALLENGE_TTL_SECONDS)
            );

            // Also persist to DB as backup challenge audit
            saveChallengeToDb(account, creationOptions.getChallenge().getBytes(), ChallengeOperationType.REGISTRATION);

            // Return browser-formatted JSON for navigator.credentials.create()
            return creationOptions.toCredentialsCreateJson();
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize creation options for user {}", userId, e);
            throw new AppException(ErrorCode.WEBAUTHN_REGISTRATION_FAILED);
        }
    }

    @Override
    @Transactional
    public WebAuthnCredentialResponse finishRegistration(Long userId, String credentialNickname, String credentialJson) {
        Account account = findAccountOrThrow(userId);

        Object cachedOptionsObj = redisTemplate.opsForValue().get(REDIS_REG_KEY_PREFIX + userId);
        if (cachedOptionsObj == null) {
            throw new AppException(ErrorCode.WEBAUTHN_CHALLENGE_NOT_FOUND);
        }

        String cachedOptionsJson = (String) cachedOptionsObj;
        try {
            PublicKeyCredentialCreationOptions request = PublicKeyCredentialCreationOptions.fromJson(cachedOptionsJson);
            PublicKeyCredential<AuthenticatorAttestationResponse, ClientRegistrationExtensionOutputs> response =
                    PublicKeyCredential.parseRegistrationResponseJson(credentialJson);

            RegistrationResult result = relyingParty.finishRegistration(
                    FinishRegistrationOptions.builder()
                            .request(request)
                            .response(response)
                            .build()
            );

            // Delete cached challenge
            redisTemplate.delete(REDIS_REG_KEY_PREFIX + userId);

            // Save new credential
            ByteBuffer buf = ByteBuffer.allocate(Long.BYTES);
            buf.putLong(account.getId());
            byte[] userHandle = buf.array();

            byte[] credentialId = result.getKeyId().getId().getBytes();
            byte[] pubKeyCose = result.getPublicKeyCose().getBytes();
            byte[] aaguid = (result.getAaguid() != null) ? result.getAaguid().getBytes() : null;

            WebAuthnCredential credential = WebAuthnCredential.builder()
                    .user(account)
                    .credentialId(credentialId)
                    .publicKeyCose(pubKeyCose)
                    .userHandle(userHandle)
                    .signatureCount(result.getSignatureCount())
                    .aaguid(aaguid)
                    .credentialNickname(credentialNickname)
                    .transports("internal")
                    .isActive(true)
                    .lastUsedAt(LocalDateTime.now())
                    .build();

            WebAuthnCredential saved = credentialRepository.save(credential);
            log.info("Successfully registered WebAuthn passkey ID: {} for user: {}", saved.getId(), account.getEmail());
            return mapToResponse(saved);

        } catch (IOException | RegistrationFailedException e) {
            log.error("WebAuthn registration failed for user {}", userId, e);
            throw new AppException(ErrorCode.WEBAUTHN_REGISTRATION_FAILED);
        }
    }

    @Override
    @Transactional
    public String startAssertion(Long userId, Long shiftId) {
        Account account = findAccountOrThrow(userId);

        List<WebAuthnCredential> activeCredentials = credentialRepository.findByUserIdAndIsActiveTrue(userId);
        if (activeCredentials.isEmpty()) {
            throw new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND);
        }

        StartAssertionOptions startOptions = StartAssertionOptions.builder()
                .username(account.getEmail())
                .userVerification(UserVerificationRequirement.REQUIRED)
                .timeout(60000L)
                .build();

        AssertionRequest assertionRequest = relyingParty.startAssertion(startOptions);

        try {
            String assertionRequestJson = assertionRequest.toJson();
            redisTemplate.opsForValue().set(
                    REDIS_ASSERT_KEY_PREFIX + userId,
                    assertionRequestJson,
                    Duration.ofSeconds(CHALLENGE_TTL_SECONDS)
            );

            saveChallengeToDb(account, assertionRequest.getPublicKeyCredentialRequestOptions().getChallenge().getBytes(), ChallengeOperationType.ASSERTION);

            // Return browser-ready JSON for navigator.credentials.get()
            return assertionRequest.toCredentialsGetJson();
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize assertion request for user {}", userId, e);
            throw new AppException(ErrorCode.WEBAUTHN_ASSERTION_FAILED);
        }
    }

    @Override
    @Transactional(noRollbackFor = AppException.class)
    public WebAuthnAssertionResult finishAssertion(Long userId, String credentialJson) {
        Account account = findAccountOrThrow(userId);

        Object cachedRequestObj = redisTemplate.opsForValue().get(REDIS_ASSERT_KEY_PREFIX + userId);
        if (cachedRequestObj == null) {
            throw new AppException(ErrorCode.WEBAUTHN_CHALLENGE_NOT_FOUND);
        }

        String cachedRequestJson = (String) cachedRequestObj;
        try {
            AssertionRequest request = AssertionRequest.fromJson(cachedRequestJson);
            PublicKeyCredential<AuthenticatorAssertionResponse, ClientAssertionExtensionOutputs> response =
                    PublicKeyCredential.parseAssertionResponseJson(credentialJson);

            AssertionResult result = relyingParty.finishAssertion(
                    FinishAssertionOptions.builder()
                            .request(request)
                            .response(response)
                            .build()
            );

            if (!result.isSuccess() || !result.isUserVerified()) {
                log.warn("WebAuthn assertion rejected: success={}, userVerified={}", result.isSuccess(), result.isUserVerified());
                throw new AppException(ErrorCode.WEBAUTHN_ASSERTION_FAILED);
            }

            // Remove challenge from Redis
            redisTemplate.delete(REDIS_ASSERT_KEY_PREFIX + userId);

            // Update credential in DB
            byte[] credentialId = result.getCredential().getCredentialId().getBytes();
            WebAuthnCredential credential = credentialRepository.findByCredentialIdAndIsActiveTrue(credentialId)
                    .orElseThrow(() -> new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND));

            credential.setSignatureCount(result.getSignatureCount());
            credential.setLastUsedAt(LocalDateTime.now());
            credentialRepository.save(credential);

            return WebAuthnAssertionResult.builder()
                    .credentialDbId(credential.getId())
                    .credentialId(credentialId)
                    .userVerified(result.isUserVerified())
                    .signatureCount(result.getSignatureCount())
                    .username(result.getUsername())
                    .build();

        } catch (InvalidSignatureCountException e) {
            redisTemplate.delete(REDIS_ASSERT_KEY_PREFIX + userId);
            credentialRepository.findByCredentialIdAndIsActiveTrue(e.getCredentialId().getBytes())
                    .ifPresent(credential -> {
                        credential.setSignatureCounterAnomaly(true);
                        credential.setCounterExpectedMinimum(e.getExpectedMinimum());
                        credential.setCounterReceived(e.getReceived());
                        credential.setCounterAnomalyDetectedAt(LocalDateTime.now());
                        credentialRepository.save(credential);
                        log.error("WebAuthn signature counter anomaly for credential {} owned by account {}: expected > {}, received {}",
                                credential.getId(), userId, e.getExpectedMinimum(), e.getReceived());
                    });
            throw new AppException(ErrorCode.WEBAUTHN_ASSERTION_FAILED);
        } catch (IOException | AssertionFailedException e) {
            log.error("WebAuthn assertion verification failed for user {}", userId, e);
            throw new AppException(ErrorCode.WEBAUTHN_ASSERTION_FAILED);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebAuthnCredentialResponse> getOwnCredentials(Long userId) {
        return credentialRepository.findByUserId(userId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void revokeOwnCredential(Long userId, Long credentialId) {
        WebAuthnCredential credential = credentialRepository.findById(credentialId)
                .orElseThrow(() -> new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND));

        if (!credential.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.ACCESS_DENIED);
        }

        credential.setActive(false);
        credentialRepository.save(credential);
        log.info("Teacher {} revoked Passkey ID {}", userId, credentialId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WebAuthnCredentialResponse> getAllCredentialsForAdmin() {
        return credentialRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void lockCredentialByAdmin(Long credentialId) {
        WebAuthnCredential credential = credentialRepository.findById(credentialId)
                .orElseThrow(() -> new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND));
        credential.setActive(!credential.isActive()); // Toggle lock/unlock
        credentialRepository.save(credential);
        log.info("Admin updated active status to {} for credential ID {}", credential.isActive(), credentialId);
    }

    @Override
    @Transactional
    public WebAuthnCredentialResponse updateCredentialByAdmin(Long credentialId, UpdateWebAuthnCredentialRequest request) {
        WebAuthnCredential credential = credentialRepository.findById(credentialId)
                .orElseThrow(() -> new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND));

        if (request.getCredentialNickname() != null && !request.getCredentialNickname().isBlank()) {
            credential.setCredentialNickname(request.getCredentialNickname().trim());
        }

        if (request.getIsActive() != null) {
            credential.setActive(request.getIsActive());
        }

        WebAuthnCredential saved = credentialRepository.save(credential);
        log.info("Admin updated credential ID {}: nickname='{}', isActive={}",
                credentialId, saved.getCredentialNickname(), saved.isActive());

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void revokeCredentialByAdmin(Long credentialId) {
        WebAuthnCredential credential = credentialRepository.findById(credentialId)
                .orElseThrow(() -> new AppException(ErrorCode.WEBAUTHN_CREDENTIAL_NOT_FOUND));
        credentialRepository.delete(credential);
        log.info("Admin permanently deleted credential ID {}", credentialId);
    }

    private Account findAccountOrThrow(Long userId) {
        return accountRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private void saveChallengeToDb(Account account, byte[] challengeToken, ChallengeOperationType opType) {
        WebAuthnChallenge challenge = WebAuthnChallenge.builder()
                .user(account)
                .challengeToken(challengeToken)
                .operationType(opType)
                .expiresAt(LocalDateTime.now().plusSeconds(CHALLENGE_TTL_SECONDS))
                .isConsumed(false)
                .build();
        challengeRepository.save(challenge);
    }

    private WebAuthnCredentialResponse mapToResponse(WebAuthnCredential c) {
        return webAuthnMapper.toCredentialResponse(c);
    }
}
