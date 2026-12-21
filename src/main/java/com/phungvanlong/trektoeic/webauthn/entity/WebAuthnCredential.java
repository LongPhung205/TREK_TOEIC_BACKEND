package com.phungvanlong.trektoeic.webauthn.entity;

import lombok.*;
import jakarta.persistence.*;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.phungvanlong.trektoeic.account.entity.Account;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * WebAuthn Credential entity — Lưu trữ Public Key theo chuẩn Yubico WebAuthn Server for Java.
 * Mỗi giáo viên có thể liên kết tối đa 3 thiết bị Passkey FIDO2.
 */
@Entity
@Table(name = "webauthn_credentials",
        indexes = {
                @Index(name = "idx_wauthn_cred_user_id", columnList = "user_id"),
                @Index(name = "idx_wauthn_cred_active", columnList = "user_id, is_active")
        })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebAuthnCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Account user;

    /**
     * Binary Credential ID do Authenticator phần cứng sinh ra (UNIQUE).
     */
    @Column(name = "credential_id", nullable = false, unique = true, columnDefinition = "BYTEA")
    private byte[] credentialId;

    /**
     * Public Key theo định dạng COSE nhị phân — lưu nguyên từ Yubico Server finishRegistration().
     */
    @Column(name = "public_key_cose", nullable = false, columnDefinition = "BYTEA")
    private byte[] publicKeyCose;

    /**
     * User Handle — UUID byte array theo chuẩn WebAuthn (gắn với tài khoản user).
     */
    @Column(name = "user_handle", nullable = false, columnDefinition = "BYTEA")
    private byte[] userHandle;

    /**
     * Bộ đếm chữ ký số — Yubico Server dùng để phát hiện Clone/Replay Attack.
     */
    @Column(name = "signature_count", nullable = false)
    @Builder.Default
    private long signatureCount = 0L;

    @Column(name = "signature_counter_anomaly", nullable = false)
    @Builder.Default
    private boolean signatureCounterAnomaly = false;

    @Column(name = "counter_expected_minimum")
    private Long counterExpectedMinimum;

    @Column(name = "counter_received")
    private Long counterReceived;

    @Column(name = "counter_anomaly_detected_at")
    private LocalDateTime counterAnomalyDetectedAt;

    /**
     * Authenticator Attestation GUID — Nhận diện dòng phần cứng thiết bị.
     */
    @Column(name = "aaguid", columnDefinition = "BYTEA")
    private byte[] aaguid;

    /**
     * Tên thiết bị do giáo viên đặt. VD: Laptop Acer GV01, MacBook Pro Touch ID.
     */
    @Column(name = "credential_nickname", nullable = false, length = 100)
    private String credentialNickname;

    /**
     * Giao thức kết nối hỗ trợ: internal, usb, nfc, ble (phân cách bằng dấu phẩy).
     */
    @Column(name = "transports", length = 100)
    private String transports;

    /**
     * FALSE khi Admin khóa tạm thời hoặc thu hồi vĩnh viễn Passkey.
     */
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;
}
