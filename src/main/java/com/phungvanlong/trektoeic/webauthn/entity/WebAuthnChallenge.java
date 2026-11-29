package com.phungvanlong.trektoeic.webauthn.entity;

import com.phungvanlong.trektoeic.account.entity.Account;
import com.phungvanlong.trektoeic.webauthn.enums.ChallengeOperationType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * WebAuthn Challenge entity — Lưu trữ challenge cryptographic cho WebAuthn handshake.
 * TTL 120s, đánh dấu is_consumed = true sau khi dùng để chống Replay Attack.
 */
@Entity
@Table(name = "webauthn_challenges",
        indexes = {
                @Index(name = "idx_wauthn_challenge_user_id", columnList = "user_id"),
                @Index(name = "idx_wauthn_challenge_expires", columnList = "expires_at")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebAuthnChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Account user;

    @Column(name = "challenge_token", nullable = false, unique = true, columnDefinition = "BYTEA")
    private byte[] challengeToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false, length = 20)
    private ChallengeOperationType operationType;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "is_consumed", nullable = false)
    @Builder.Default
    private boolean isConsumed = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
