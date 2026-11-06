-- ===================================================================
-- V1__create_auth_tables.sql
-- Khởi tạo các bảng phục vụ phân hệ Xác thực (FC_dangnhap_dangki_quenmatkhau)
-- Hệ cơ sở dữ liệu: PostgreSQL 16
-- ===================================================================

-- 1. BẢNG ROLE (Vai trò hệ thống)
CREATE TABLE IF NOT EXISTS role (
    id SERIAL PRIMARY KEY,
    role_code VARCHAR(30) NOT NULL UNIQUE,
    role_name VARCHAR(50) NOT NULL
);

-- Seed các roles mặc định theo đặc tả phân quyền: USER -> STUDENT -> TEACHER -> ADMIN
INSERT INTO role (role_code, role_name) VALUES
    ('USER', 'Người dùng'),
    ('STUDENT', 'Học viên'),
    ('TEACHER', 'Giảng viên'),
    ('ADMIN', 'Quản trị viên')
ON CONFLICT (role_code) DO NOTHING;

-- 2. BẢNG ACCOUNT (Tài khoản người dùng)
CREATE TABLE IF NOT EXISTS account (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone_number VARCHAR(10) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role_id INT NOT NULL REFERENCES role(id),
    status_account VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    failed_attempts INT NOT NULL DEFAULT 0,
    lock_until TIMESTAMP NULL,
    last_login_at TIMESTAMP NULL,
    last_login_ip VARCHAR(45) NULL,
    registration_ip VARCHAR(45) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_status_account CHECK (status_account IN ('PENDING', 'ACTIVE', 'BANNED'))
);

CREATE INDEX IF NOT EXISTS idx_account_email ON account(email);
CREATE INDEX IF NOT EXISTS idx_account_phone ON account(phone_number);
CREATE INDEX IF NOT EXISTS idx_account_status ON account(status_account);

-- 3. BẢNG USER_PROFILE (Thông tin cá nhân người dùng, quan hệ 1-1 với account)
CREATE TABLE IF NOT EXISTS user_profile (
    account_id BIGINT PRIMARY KEY REFERENCES account(id) ON DELETE CASCADE,
    full_name VARCHAR(100) NOT NULL,
    date_of_birth DATE NULL,
    avatar_url VARCHAR(255) NULL,
    updated_at TIMESTAMP NULL
);

-- 4. BẢNG STUDENT_PROFILE (Hồ sơ học tập TOEIC của học viên, quan hệ 1-1 với account)
CREATE TABLE IF NOT EXISTS student_profile (
    account_id BIGINT PRIMARY KEY REFERENCES account(id) ON DELETE CASCADE,
    placement_score INT NULL,
    target_score INT NULL,
    current_level VARCHAR(50) NULL,
    CONSTRAINT chk_target_score CHECK (target_score IS NULL OR (target_score >= 10 AND target_score <= 990 AND target_score % 5 = 0))
);

-- 5. BẢNG PASSWORD_RESET_TOKEN (Token khôi phục mật khẩu qua email, hiệu lực 15 phút)
CREATE TABLE IF NOT EXISTS password_reset_token (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    token VARCHAR(100) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    is_used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_password_reset_token_token ON password_reset_token(token);
CREATE INDEX IF NOT EXISTS idx_password_reset_token_account_id ON password_reset_token(account_id);

-- 6. BẢNG ACCOUNT_SESSION (Quản lý thiết bị đăng nhập và refresh token)
CREATE TABLE IF NOT EXISTS account_session (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    refresh_token_hash VARCHAR(255) NOT NULL UNIQUE,
    device_name VARCHAR(100) NULL,
    browser VARCHAR(50) NULL,
    os VARCHAR(50) NULL,
    ip_address VARCHAR(45) NOT NULL,
    last_active_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_account_session_hash ON account_session(refresh_token_hash);
CREATE INDEX IF NOT EXISTS idx_account_session_account_id ON account_session(account_id);

