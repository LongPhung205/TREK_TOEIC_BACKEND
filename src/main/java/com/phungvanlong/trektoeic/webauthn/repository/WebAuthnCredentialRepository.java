package com.phungvanlong.trektoeic.webauthn.repository;

import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WebAuthnCredentialRepository extends JpaRepository<WebAuthnCredential, Long> {

    List<WebAuthnCredential> findByUserIdAndIsActiveTrue(Long userId);

    List<WebAuthnCredential> findByUserId(Long userId);

    List<WebAuthnCredential> findByUser_EmailAndIsActiveTrue(String email);

    Optional<WebAuthnCredential> findByCredentialIdAndIsActiveTrue(byte[] credentialId);

    Optional<WebAuthnCredential> findByCredentialId(byte[] credentialId);

    Optional<WebAuthnCredential> findFirstByUserHandle(byte[] userHandle);

    Optional<WebAuthnCredential> findByCredentialIdAndUserHandle(byte[] credentialId, byte[] userHandle);

    long countByUserIdAndIsActiveTrue(Long userId);

    List<WebAuthnCredential> findAllByOrderByCreatedAtDesc();
}
