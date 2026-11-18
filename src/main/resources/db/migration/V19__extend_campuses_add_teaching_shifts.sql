-- ===================================================================
-- V19: PHÂN HỆ CHẤM CÔNG — Mở rộng campuses & tạo teaching_shifts
-- Module: FC_chamcong (Attendance Authentication & Management)
-- Author: Phung Van Long
-- Description:
--   1. ALTER TABLE campuses: thêm cột GPS Geofencing & Network IP Validation
--   2. CREATE TABLE teaching_shifts: lịch phân công ca giảng dạy thực tế
-- ===================================================================

-- ============================================================
-- 1. MỞ RỘNG bảng campuses (đã tạo từ V9)
--    Thêm cột hỗ trợ GPS Geofencing & Network IP Validation
-- ============================================================
ALTER TABLE campuses
    ADD COLUMN IF NOT EXISTS latitude               DOUBLE PRECISION NULL,
    ADD COLUMN IF NOT EXISTS longitude              DOUBLE PRECISION NULL,
    ADD COLUMN IF NOT EXISTS geofence_radius_meters INT NOT NULL DEFAULT 50,
    ADD COLUMN IF NOT EXISTS allowed_ip_ranges      TEXT NULL,
    ADD COLUMN IF NOT EXISTS allowed_wifi_ssid      VARCHAR(100) NULL,
    ADD COLUMN IF NOT EXISTS is_network_enforced    BOOLEAN NOT NULL DEFAULT FALSE;

-- Partial index cho GPS lookup (chỉ index campus có tọa độ GPS)
CREATE INDEX IF NOT EXISTS idx_campus_geofence
    ON campuses (latitude, longitude)
    WHERE latitude IS NOT NULL AND longitude IS NOT NULL;

COMMENT ON COLUMN campuses.latitude IS 'Vĩ độ GPS của tâm cơ sở (dùng cho Haversine Geofencing)';
COMMENT ON COLUMN campuses.longitude IS 'Kinh độ GPS của tâm cơ sở (dùng cho Haversine Geofencing)';
COMMENT ON COLUMN campuses.geofence_radius_meters IS 'Bán kính vùng địa giới cho phép chấm công (mét). Mặc định 50m';
COMMENT ON COLUMN campuses.allowed_ip_ranges IS 'Danh sách IP/CIDR mạng Wi-Fi nội bộ cơ sở, cách nhau dấu phẩy. VD: 118.70.12.34/32,10.0.0.0/24';
COMMENT ON COLUMN campuses.allowed_wifi_ssid IS 'Tên mạng Wi-Fi SSID tại cơ sở. VD: TREK_TOEIC_TEACHER';
COMMENT ON COLUMN campuses.is_network_enforced IS 'TRUE: Bắt buộc kết nối đúng IP cơ sở. FALSE: Linh hoạt (4G/5G được phép)';

-- ============================================================
-- 2. BẢNG TEACHING_SHIFTS (Ca giảng dạy được phân công cho giáo viên)
--    Khác với scheduled_sessions (phục vụ lịch học sinh):
--    Bảng này ghi nhận ca làm việc cụ thể của giáo viên
--    tại từng cơ sở chi nhánh, dùng làm căn cứ chấm công.
-- ============================================================
CREATE TABLE IF NOT EXISTS teaching_shifts (
    id                      BIGSERIAL PRIMARY KEY,
    shift_code              VARCHAR(50) NOT NULL UNIQUE,
    class_session_id        BIGINT NULL REFERENCES scheduled_sessions(id) ON DELETE SET NULL,
    teacher_id              BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    campus_id               BIGINT NOT NULL REFERENCES campuses(id) ON DELETE RESTRICT,
    room_name               VARCHAR(50) NOT NULL DEFAULT '',
    scheduled_start_time    TIMESTAMP NOT NULL,
    scheduled_end_time      TIMESTAMP NOT NULL,
    shift_type              VARCHAR(30) NOT NULL DEFAULT 'OFFLINE',
    shift_status            VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    created_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted              BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT chk_teaching_shift_type CHECK (
        shift_type IN ('OFFLINE', 'TUTORING', 'EXAM_PROCTOR')
    ),
    CONSTRAINT chk_teaching_shift_status CHECK (
        shift_status IN ('SCHEDULED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')
    ),
    CONSTRAINT chk_shift_times CHECK (
        scheduled_end_time > scheduled_start_time
    )
);

CREATE INDEX IF NOT EXISTS idx_shift_teacher_id     ON teaching_shifts (teacher_id);
CREATE INDEX IF NOT EXISTS idx_shift_campus_id      ON teaching_shifts (campus_id);
CREATE INDEX IF NOT EXISTS idx_shift_scheduled_start ON teaching_shifts (scheduled_start_time);
CREATE INDEX IF NOT EXISTS idx_shift_status         ON teaching_shifts (shift_status);
CREATE INDEX IF NOT EXISTS idx_shift_code           ON teaching_shifts (shift_code);
CREATE INDEX IF NOT EXISTS idx_shift_session_id     ON teaching_shifts (class_session_id)
    WHERE class_session_id IS NOT NULL;

COMMENT ON TABLE teaching_shifts IS 'Ca giảng dạy được phân công cho giáo viên — căn cứ chấm công 5 lớp xác thực';
COMMENT ON COLUMN teaching_shifts.shift_code IS 'Mã ca duy nhất. Quy tắc: SFT-[YYYYMMDD]-[teacher_id]';
COMMENT ON COLUMN teaching_shifts.class_session_id IS 'Liên kết buổi học tương ứng (nullable nếu không phải ca lớp học)';
COMMENT ON COLUMN teaching_shifts.shift_type IS 'OFFLINE: Dạy tại cơ sở | TUTORING: Trợ giảng | EXAM_PROCTOR: Coi thi';
COMMENT ON COLUMN teaching_shifts.shift_status IS 'SCHEDULED -> IN_PROGRESS -> COMPLETED | CANCELLED';
