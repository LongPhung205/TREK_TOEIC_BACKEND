package com.phungvanlong.trektoeic.webauthn.service.impl;

import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RegisteredCredential;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.account.repository.AccountRepository;
import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import com.phungvanlong.trektoeic.webauthn.repository.WebAuthnCredentialRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.util.stream.Collectors;

/**
 * Adapter implementing Yubico CredentialRepository interface on top of Spring Data JPA repositories.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JpaCredentialRepositoryAdapter implements CredentialRepository {

    private final WebAuthnCredentialRepository credentialRepository;
    private final AccountRepository accountRepository;

    @Override
    public Set<PublicKeyCredentialDescriptor> getCredentialIdsForUsername(String username) {
        List<WebAuthnCredential> credentials = credentialRepository.findByUser_EmailAndIsActiveTrue(username);
        return credentials.stream()
                .map(c -> PublicKeyCredentialDescriptor.builder()
                        .id(new ByteArray(c.getCredentialId()))
                        .build())
                .collect(Collectors.toSet());
    }

    @Override
    public Optional<ByteArray> getUserHandleForUsername(String username) {
        Optional<Account> accountOpt = accountRepository.findByEmail(username);
        if (accountOpt.isEmpty()) {
            return Optional.empty();
        }
        Account account = accountOpt.get();
        // Deterministic userHandle from account id
        ByteBuffer buffer = ByteBuffer.allocate(Long.BYTES);
        buffer.putLong(account.getId());
        return Optional.of(new ByteArray(buffer.array()));
    }

    @Override
    public Optional<String> getUsernameForUserHandle(ByteArray userHandle) {
        Optional<WebAuthnCredential> credentialOpt = credentialRepository.findFirstByUserHandle(userHandle.getBytes());
        if (credentialOpt.isPresent()) {
            return Optional.of(credentialOpt.get().getUser().getEmail());
        }
        // Fallback: decode account ID
        if (userHandle.size() == Long.BYTES) {
            ByteBuffer buffer = ByteBuffer.wrap(userHandle.getBytes());
            long accountId = buffer.getLong();
            return accountRepository.findById(accountId).map(Account::getEmail);
        }
        return Optional.empty();
    }

    @Override
    public Optional<RegisteredCredential> lookup(ByteArray credentialId, ByteArray userHandle) {
        return credentialRepository.findByCredentialIdAndIsActiveTrue(credentialId.getBytes())
                .filter(c -> Arrays.equals(c.getUserHandle(), userHandle.getBytes()))
                .map(this::toRegisteredCredential);
    }

    @Override
    public Set<RegisteredCredential> lookupAll(ByteArray credentialId) {
        return credentialRepository.findByCredentialIdAndIsActiveTrue(credentialId.getBytes())
                .map(this::toRegisteredCredential)
                .map(Collections::singleton)
                .orElse(Collections.emptySet());
    }

    private RegisteredCredential toRegisteredCredential(WebAuthnCredential c) {
        return RegisteredCredential.builder()
                .credentialId(new ByteArray(c.getCredentialId()))
                .userHandle(new ByteArray(c.getUserHandle()))
                .publicKeyCose(new ByteArray(c.getPublicKeyCose()))
                .signatureCount(c.getSignatureCount())
                .build();
    }
}
