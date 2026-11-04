-- ===================================================================
-- V2__create_account_management_tables.sql
-- Khởi tạo & mở rộng cấu trúc bảng cho phân hệ Quản lý tài khoản (FC_Quanlytaikhoan)
-- Hệ cơ sở dữ liệu: PostgreSQL 16
-- ===================================================================

-- 1. Bổ sung các trường thông tin mở rộng cho USER_PROFILE
ALTER TABLE user_profile 
    ADD COLUMN IF NOT EXISTS gender VARCHAR(10) NULL,
    ADD COLUMN IF NOT EXISTS address VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS bio TEXT NULL;

DO $$ 
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_user_profile_gender'
    ) THEN
        ALTER TABLE user_profile 
            ADD CONSTRAINT chk_user_profile_gender 
            CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER'));
    END IF;
END $$;

-- 2. Bổ sung trường thời gian cập nhật cho STUDENT_PROFILE
ALTER TABLE student_profile 
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NULL;

-- 3. Bổ sung vị trí địa lý ước tính cho ACCOUNT_SESSION
ALTER TABLE account_session 
    ADD COLUMN IF NOT EXISTS location VARCHAR(100) NULL;

-- 4. BẢNG TEACHER_PROFILE (Hồ sơ chuyên môn của Giảng viên, quan hệ 1-1 với account)
CREATE TABLE IF NOT EXISTS teacher_profile (
    account_id BIGINT PRIMARY KEY REFERENCES account(id) ON DELETE CASCADE,
    teacher_code VARCHAR(30) UNIQUE NULL,
    specialization VARCHAR(150) NULL,
    toeic_score INT NULL,
    experience_years INT NULL,
    certificate_details TEXT NULL,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_teacher_toeic CHECK (toeic_score IS NULL OR (toeic_score >= 0 AND toeic_score <= 990))
);

CREATE INDEX IF NOT EXISTS idx_teacher_profile_code ON teacher_profile(teacher_code);

-- 5. BẢNG USER_NOTIFICATION_SETTING (Cấu hình tùy chọn nhận thông báo của người dùng)
CREATE TABLE IF NOT EXISTS user_notification_setting (
    account_id BIGINT PRIMARY KEY REFERENCES account(id) ON DELETE CASCADE,
    notify_schedule_email BOOLEAN NOT NULL DEFAULT TRUE,
    notify_exam_email BOOLEAN NOT NULL DEFAULT TRUE,
    notify_marketing_email BOOLEAN NOT NULL DEFAULT FALSE,
    notify_web_push BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. BẢNG ACCOUNT_AUDIT_LOG (Nhật ký kiểm toán an ninh và hoạt động tài khoản)
CREATE TABLE IF NOT EXISTS account_audit_log (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    action_type VARCHAR(50) NOT NULL,
    action_description VARCHAR(255) NULL,
    ip_address VARCHAR(45) NOT NULL,
    user_agent TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_account_audit_log_account ON account_audit_log(account_id);
CREATE INDEX IF NOT EXISTS idx_account_audit_log_created_at ON account_audit_log(created_at);
CREATE INDEX IF NOT EXISTS idx_account_audit_log_action_type ON account_audit_log(action_type);

