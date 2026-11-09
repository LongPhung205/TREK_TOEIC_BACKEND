-- ===================================================================
-- V9: CREATE CAMPUSES TABLE & SEED DEFAULT CAMPUSES
-- Quản trị cơ sở đào tạo động (Thêm/Sửa/Xóa cơ sở cho Admin)
-- ===================================================================

CREATE TABLE IF NOT EXISTS campuses (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NULL,
    phone VARCHAR(20) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_campus_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX IF NOT EXISTS idx_campus_code ON campuses(code);
CREATE INDEX IF NOT EXISTS idx_campus_status ON campuses(status);

-- Seed existing campuses for backwards compatibility
INSERT INTO campuses (code, name, address, phone, status, created_at, updated_at, is_deleted)
VALUES
    ('CAU_GIAY', 'Cơ sở Cầu Giấy', 'Số 26, Dịch Vọng Hậu, Cầu Giấy, Hà Nội', '0912345678', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, FALSE),
    ('BACH_KHOA', 'Cơ sở Bách Khoa', 'Số 1, Đại Cồ Việt, Hai Bà Trưng, Hà Nội', '0987654321', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, FALSE)
ON CONFLICT (code) DO NOTHING;

