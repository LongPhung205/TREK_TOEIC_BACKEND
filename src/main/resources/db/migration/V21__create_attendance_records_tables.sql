-- ===================================================================
-- V21: PHÂN HỆ CHẤM CÔNG — attendance_records + attendance_adjustments
-- Module: FC_chamcong (Attendance Authentication & Management)
-- Author: Phung Van Long
-- Description:
--   1. CREATE TABLE attendance_records:    Bản ghi chấm công 5 lớp xác thực
--   2. CREATE TABLE attendance_adjustments: Đơn giải trình bổ sung công
-- ===================================================================

-- ============================================================
-- 1. BẢNG ATTENDANCE_RECORDS
--    Ghi nhận kết quả Check-in / Check-out của từng ca dạy.
--    Lưu đầy đủ audit log 5 lớp: JWT, WebAuthn, GPS, Network, Status.
-- ============================================================
CREATE TABLE IF NOT EXISTS attendance_records (
    id                           BIGSERIAL PRIMARY KEY,
    shift_id                     BIGINT NOT NULL REFERENCES teaching_shifts(id) ON DELETE RESTRICT,
    teacher_id                   BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    campus_id                    BIGINT NOT NULL REFERENCES campuses(id) ON DELETE RESTRICT,

    -- Check-in fields
    check_in_time                TIMESTAMP NULL,
    check_in_lat                 DOUBLE PRECISION NULL,
    check_in_lng                 DOUBLE PRECISION NULL,
    check_in_distance_meters     DOUBLE PRECISION NULL,
    check_in_ip                  VARCHAR(45) NULL,
    check_in_credential_id       BIGINT NULL REFERENCES webauthn_credentials(id) ON DELETE SET NULL,
    check_in_user_verified       BOOLEAN NOT NULL DEFAULT FALSE,

    -- Check-out fields
    check_out_time               TIMESTAMP NULL,
    check_out_lat                DOUBLE PRECISION NULL,
    check_out_lng                DOUBLE PRECISION NULL,
    check_out_distance_meters    DOUBLE PRECISION NULL,
    check_out_ip                 VARCHAR(45) NULL,
    check_out_credential_id      BIGINT NULL REFERENCES webauthn_credentials(id) ON DELETE SET NULL,

    -- Verification status (5-layer audit)
    gps_status                   VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    network_status               VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attendance_status            VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    actual_teaching_hours        DECIMAL(4, 2) NOT NULL DEFAULT 0.00,
    note                         TEXT NULL,

    created_at                   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted                   BOOLEAN NOT NULL DEFAULT FALSE,

    -- 1 ca dạy chỉ có 1 bản ghi chấm công
    CONSTRAINT uq_attendance_per_shift UNIQUE (shift_id),

    CONSTRAINT chk_att_gps_status CHECK (
        gps_status IN ('IN_RANGE', 'OUT_OF_RANGE', 'GPS_ERROR', 'PENDING')
    ),
    CONSTRAINT chk_att_network_status CHECK (
        network_status IN ('MATCHED', 'UNMATCHED', 'SKIPPED', 'PENDING')
    ),
    CONSTRAINT chk_att_attendance_status CHECK (
        attendance_status IN ('VALID', 'LATE', 'EARLY_DEPARTURE', 'MISSED_CHECKOUT', 'INVALID', 'PENDING')
    )
);

CREATE INDEX IF NOT EXISTS idx_att_rec_teacher_id
    ON attendance_records (teacher_id);
CREATE INDEX IF NOT EXISTS idx_att_rec_shift_id
    ON attendance_records (shift_id);
CREATE INDEX IF NOT EXISTS idx_att_rec_check_in_time
    ON attendance_records (check_in_time)
    WHERE check_in_time IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_att_rec_status
    ON attendance_records (attendance_status);
CREATE INDEX IF NOT EXISTS idx_att_rec_campus_date
    ON attendance_records (campus_id, check_in_time);

COMMENT ON TABLE attendance_records IS 'Bản ghi chấm công giáo viên — audit log đầy đủ 5 lớp xác thực (JWT, WebAuthn, GPS, Network, Attendance Service)';
COMMENT ON COLUMN attendance_records.check_in_distance_meters IS 'Khoảng cách Haversine tính từ GPS giáo viên tới tâm cơ sở (mét)';
COMMENT ON COLUMN attendance_records.check_in_user_verified IS 'TRUE nếu Yubico Server xác nhận userVerification=required thành công (PIN/sinh trắc học)';
COMMENT ON COLUMN attendance_records.gps_status IS 'IN_RANGE: Trong geofence | OUT_OF_RANGE: Ngoài vùng | GPS_ERROR: Lỗi định vị';
COMMENT ON COLUMN attendance_records.network_status IS 'MATCHED: IP khớp cơ sở | UNMATCHED: IP không khớp | SKIPPED: Cơ sở không bắt buộc mạng';
COMMENT ON COLUMN attendance_records.attendance_status IS 'VALID: Đúng giờ | LATE: Đi muộn | EARLY_DEPARTURE: Về sớm | MISSED_CHECKOUT: Quên check-out | INVALID | PENDING';
COMMENT ON COLUMN attendance_records.actual_teaching_hours IS 'Số giờ giảng dạy thực tế = (check_out_time - check_in_time) làm tròn 2 chữ số thập phân';

-- ============================================================
-- 2. BẢNG ATTENDANCE_ADJUSTMENTS
--    Đơn giải trình bổ sung công của giáo viên
--    khi gặp sự cố mạng, lỗi GPS, hoặc quên thao tác.
--    Admin thẩm định và phê duyệt/từ chối từng đơn.
-- ============================================================
CREATE TABLE IF NOT EXISTS attendance_adjustments (
    id                     BIGSERIAL PRIMARY KEY,
    attendance_id          BIGINT NOT NULL REFERENCES attendance_records(id) ON DELETE CASCADE,
    shift_id               BIGINT NOT NULL REFERENCES teaching_shifts(id) ON DELETE CASCADE,
    teacher_id             BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    adjustment_type        VARCHAR(30) NOT NULL,
    requested_check_in     TIMESTAMP NULL,
    requested_check_out    TIMESTAMP NULL,
    reason                 TEXT NOT NULL,
    proof_image_url        VARCHAR(500) NULL,
    approval_status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    admin_response_note    TEXT NULL,
    reviewed_by            BIGINT NULL REFERENCES account(id) ON DELETE SET NULL,
    reviewed_at            TIMESTAMP NULL,
    created_at             TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_adj_adjustment_type CHECK (
        adjustment_type IN (
            'FORGOT_CHECK_IN',
            'FORGOT_CHECK_OUT',
            'TECHNICAL_ERROR',
            'LOCATION_MISMATCH'
        )
    ),
    CONSTRAINT chk_adj_approval_status CHECK (
        approval_status IN ('PENDING', 'APPROVED', 'REJECTED')
    )
);

CREATE INDEX IF NOT EXISTS idx_adj_teacher_id
    ON attendance_adjustments (teacher_id);
CREATE INDEX IF NOT EXISTS idx_adj_attendance_id
    ON attendance_adjustments (attendance_id);
CREATE INDEX IF NOT EXISTS idx_adj_approval_status
    ON attendance_adjustments (approval_status)
    WHERE approval_status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_adj_shift_id
    ON attendance_adjustments (shift_id);

COMMENT ON TABLE attendance_adjustments IS 'Đơn giải trình bổ sung giờ công của giáo viên — Admin thẩm định và phê duyệt/từ chối';
COMMENT ON COLUMN attendance_adjustments.adjustment_type IS 'FORGOT_CHECK_IN | FORGOT_CHECK_OUT | TECHNICAL_ERROR | LOCATION_MISMATCH';
COMMENT ON COLUMN attendance_adjustments.approval_status IS 'PENDING: Chờ duyệt | APPROVED: Đã phê duyệt | REJECTED: Đã từ chối';
COMMENT ON COLUMN attendance_adjustments.proof_image_url IS 'URL ảnh minh chứng (MinIO/S3). VD: Ảnh lớp học, biên bản xác nhận';
COMMENT ON COLUMN attendance_adjustments.reviewed_by IS 'FK account.id của Admin thực hiện thẩm định';
