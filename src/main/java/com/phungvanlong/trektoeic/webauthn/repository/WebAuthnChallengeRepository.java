package com.phungvanlong.trektoeic.webauthn.repository;

import com.phungvanlong.trektoeic.webauthn.entity.WebAuthnChallenge;
import com.phungvanlong.trektoeic.webauthn.enums.ChallengeOperationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface WebAuthnChallengeRepository extends JpaRepository<WebAuthnChallenge, Long> {

    Optional<WebAuthnChallenge> findByChallengeTokenAndOperationTypeAndIsConsumedFalseAndExpiresAtAfter(
            byte[] challengeToken,
            ChallengeOperationType operationType,
            LocalDateTime now
    );

    Optional<WebAuthnChallenge> findByUserIdAndOperationTypeAndIsConsumedFalseAndExpiresAtAfter(
            Long userId,
            ChallengeOperationType operationType,
            LocalDateTime now
    );

    void deleteByExpiresAtBefore(LocalDateTime now);
}
