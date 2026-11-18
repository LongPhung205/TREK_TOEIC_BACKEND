-- ===================================================================
-- V20: PHÂN HỆ CHẤM CÔNG — Bảng WebAuthn (Yubico FIDO2 Passkey)
-- Module: FC_chamcong (Attendance Authentication & Management)
-- Author: Phung Van Long
-- Description:
--   1. CREATE TABLE webauthn_credentials: Lưu trữ khóa Passkey FIDO2 theo chuẩn Yubico Server
--   2. CREATE TABLE webauthn_challenges:  Quản lý challenge bảo mật cho Registration/Assertion
-- ===================================================================

-- ============================================================
-- 1. BẢNG WEBAUTHN_CREDENTIALS
--    Lưu trữ Public Key theo chuẩn Yubico WebAuthn Server for Java
--    (com.yubico:webauthn-server-core)
--    Mỗi giáo viên có thể liên kết tối đa 3 thiết bị Passkey.
-- ============================================================
CREATE TABLE IF NOT EXISTS webauthn_credentials (
    id                   BIGSERIAL PRIMARY KEY,
    user_id              BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    credential_id        BYTEA NOT NULL UNIQUE,
    public_key_cose      BYTEA NOT NULL,
    user_handle          BYTEA NOT NULL,
    signature_count      BIGINT NOT NULL DEFAULT 0,
    aaguid               BYTEA NULL,
    credential_nickname  VARCHAR(100) NOT NULL,
    transports           VARCHAR(100) NULL,
    is_active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_used_at         TIMESTAMP NULL
);

CREATE INDEX IF NOT EXISTS idx_wauthn_cred_user_id
    ON webauthn_credentials (user_id);

CREATE INDEX IF NOT EXISTS idx_wauthn_cred_active
    ON webauthn_credentials (user_id, is_active)
    WHERE is_active = TRUE;

COMMENT ON TABLE webauthn_credentials IS 'Khóa Passkey FIDO2 đăng ký qua Yubico WebAuthn Server for Java';
COMMENT ON COLUMN webauthn_credentials.credential_id IS 'Binary Credential ID do Authenticator phần cứng sinh ra';
COMMENT ON COLUMN webauthn_credentials.public_key_cose IS 'Public Key theo định dạng COSE nhị phân (lưu nguyên từ Yubico Server)';
COMMENT ON COLUMN webauthn_credentials.user_handle IS 'UUID byte array — User Handle theo chuẩn WebAuthn (gắn với tài khoản user)';
COMMENT ON COLUMN webauthn_credentials.signature_count IS 'Bộ đếm chữ ký số — Yubico Server dùng để phát hiện Clone/Replay Attack';
COMMENT ON COLUMN webauthn_credentials.aaguid IS 'Authenticator Attestation GUID — Nhận diện dòng phần cứng thiết bị';
COMMENT ON COLUMN webauthn_credentials.credential_nickname IS 'Tên thiết bị do giáo viên đặt. VD: Laptop Acer GV01';
COMMENT ON COLUMN webauthn_credentials.transports IS 'Giao thức kết nối hỗ trợ: internal, usb, nfc, ble (phân cách bằng dấu phẩy)';
COMMENT ON COLUMN webauthn_credentials.is_active IS 'FALSE khi Admin khóa tạm thời hoặc thu hồi vĩnh viễn Passkey';

-- ============================================================
-- 2. BẢNG WEBAUTHN_CHALLENGES
--    Lưu trữ Challenge bảo mật cho handshake WebAuthn.
--    Challenge có TTL 120 giây, is_consumed = TRUE sau khi dùng
--    để chống Replay Attack.
--    (Redis là primary cache; bảng này là fallback DB)
-- ============================================================
CREATE TABLE IF NOT EXISTS webauthn_challenges (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    challenge_token BYTEA NOT NULL UNIQUE,
    operation_type  VARCHAR(20) NOT NULL,
    expires_at      TIMESTAMP NOT NULL,
    is_consumed     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_challenge_operation_type CHECK (
        operation_type IN ('REGISTRATION', 'ASSERTION')
    )
);

CREATE INDEX IF NOT EXISTS idx_wauthn_challenge_user_id
    ON webauthn_challenges (user_id);

CREATE INDEX IF NOT EXISTS idx_wauthn_challenge_expires
    ON webauthn_challenges (expires_at)
    WHERE is_consumed = FALSE;

COMMENT ON TABLE webauthn_challenges IS 'Challenge bảo mật ngẫu nhiên cho WebAuthn handshake (Registration & Assertion)';
COMMENT ON COLUMN webauthn_challenges.challenge_token IS 'Cryptographic nonce (32 bytes ngẫu nhiên) sinh bởi Yubico RelyingParty';
COMMENT ON COLUMN webauthn_challenges.operation_type IS 'REGISTRATION: Đăng ký thiết bị mới | ASSERTION: Xác thực chấm công';
COMMENT ON COLUMN webauthn_challenges.expires_at IS 'Thời điểm hết hiệu lực — mặc định NOW() + 120 giây';
COMMENT ON COLUMN webauthn_challenges.is_consumed IS 'TRUE sau khi challenge được sử dụng thành công (chống Replay Attack)';
