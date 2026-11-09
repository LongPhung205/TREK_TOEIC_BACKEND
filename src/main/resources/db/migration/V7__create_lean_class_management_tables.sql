-- ===================================================================
-- V7: LEAN CLASS MANAGEMENT TABLES (FC_quanlylophoc)
-- 1. classrooms: Danh mục phòng học (Off-line, Online, Hybrid)
-- 2. class_schedules: Lịch học định kỳ hàng tuần theo lớp
-- 3. scheduled_sessions: Buổi học thực tế sinh tự động né ngày lễ
-- 4. student_class_transfers: Quản lý yêu cầu & lịch sử chuyển lớp
-- 5. student_suspensions: Quản lý yêu cầu bảo lưu & học lại
-- ===================================================================

-- 1. CẬP NHẬT RÀNG BUỘC HÌNH THỨC HỌC CỦA COURSE_CLASS (Hỗ trợ HYBRID)
ALTER TABLE course_class DROP CONSTRAINT IF EXISTS chk_class_format;
ALTER TABLE course_class ADD CONSTRAINT chk_class_format CHECK (learning_format IN ('ONLINE', 'OFFLINE', 'HYBRID'));

-- 2. BẢNG CLASSROOMS (Phòng học tại cơ sở hoặc phòng Online)
CREATE TABLE IF NOT EXISTS classrooms (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    campus VARCHAR(50) NOT NULL,
    room_type VARCHAR(20) NOT NULL DEFAULT 'OFFLINE',
    capacity INT NOT NULL,
    equipment_tags TEXT NULL DEFAULT '[]',
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_classroom_room_type CHECK (room_type IN ('OFFLINE', 'ONLINE', 'HYBRID')),
    CONSTRAINT chk_classroom_status CHECK (status IN ('AVAILABLE', 'MAINTENANCE'))
);

CREATE INDEX IF NOT EXISTS idx_classroom_code ON classrooms(code);
CREATE INDEX IF NOT EXISTS idx_classroom_campus ON classrooms(campus);
CREATE INDEX IF NOT EXISTS idx_classroom_status ON classrooms(status);

-- 3. BẢNG CLASS_SCHEDULES (Khuôn mẫu Lịch học định kỳ hàng tuần của Lớp)
CREATE TABLE IF NOT EXISTS class_schedules (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES course_class(id) ON DELETE CASCADE,
    day_of_week INT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    default_classroom_id BIGINT NULL REFERENCES classrooms(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_class_schedules_day CHECK (day_of_week BETWEEN 2 AND 8)
);

CREATE INDEX IF NOT EXISTS idx_class_schedules_class_id ON class_schedules(class_id);
CREATE INDEX IF NOT EXISTS idx_class_schedules_classroom ON class_schedules(default_classroom_id);

-- 4. BẢNG SCHEDULED_SESSIONS (Các buổi học thực tế được sinh ra, phục vụ điểm danh, dạy thay, LiveKit)
CREATE TABLE IF NOT EXISTS scheduled_sessions (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES course_class(id) ON DELETE CASCADE,
    session_number INT NOT NULL,
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    classroom_id BIGINT NULL REFERENCES classrooms(id) ON DELETE SET NULL,
    teacher_id BIGINT NOT NULL REFERENCES account(id),
    is_substitute BOOLEAN NOT NULL DEFAULT FALSE,
    original_teacher_id BIGINT NULL REFERENCES account(id),
    session_type VARCHAR(20) NOT NULL DEFAULT 'REGULAR',
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    livekit_room_name VARCHAR(100) NULL,
    note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_session_type CHECK (session_type IN ('REGULAR', 'MAKEUP')),
    CONSTRAINT chk_session_status CHECK (status IN ('SCHEDULED', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_scheduled_sessions_class_id ON scheduled_sessions(class_id);
CREATE INDEX IF NOT EXISTS idx_scheduled_sessions_date ON scheduled_sessions(session_date);
CREATE INDEX IF NOT EXISTS idx_scheduled_sessions_classroom ON scheduled_sessions(classroom_id, session_date);
CREATE INDEX IF NOT EXISTS idx_scheduled_sessions_teacher ON scheduled_sessions(teacher_id, session_date);

-- 5. BẢNG STUDENT_CLASS_TRANSFERS (Quản lý chuyển lớp học viên)
CREATE TABLE IF NOT EXISTS student_class_transfers (
    id BIGSERIAL PRIMARY KEY,
    student_account_id BIGINT NOT NULL REFERENCES account(id),
    from_class_id BIGINT NOT NULL REFERENCES course_class(id),
    to_class_id BIGINT NOT NULL REFERENCES course_class(id),
    request_reason TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    approved_by_id BIGINT NULL REFERENCES account(id),
    approval_note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_transfer_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_transfers_student ON student_class_transfers(student_account_id);
CREATE INDEX IF NOT EXISTS idx_transfers_from_class ON student_class_transfers(from_class_id);
CREATE INDEX IF NOT EXISTS idx_transfers_to_class ON student_class_transfers(to_class_id);
CREATE INDEX IF NOT EXISTS idx_transfers_status ON student_class_transfers(status);

-- 6. BẢNG STUDENT_SUSPENSIONS (Quản lý bảo lưu & học lại)
CREATE TABLE IF NOT EXISTS student_suspensions (
    id BIGSERIAL PRIMARY KEY,
    student_account_id BIGINT NOT NULL REFERENCES account(id),
    class_id BIGINT NOT NULL REFERENCES course_class(id),
    completed_sessions_count INT NOT NULL DEFAULT 0,
    reason TEXT NOT NULL,
    suspended_at DATE NOT NULL,
    expired_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUSPENDED',
    resumed_class_id BIGINT NULL REFERENCES course_class(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_suspension_status CHECK (status IN ('SUSPENDED', 'RESUMED', 'EXPIRED'))
);

CREATE INDEX IF NOT EXISTS idx_suspensions_student ON student_suspensions(student_account_id);
CREATE INDEX IF NOT EXISTS idx_suspensions_class ON student_suspensions(class_id);
CREATE INDEX IF NOT EXISTS idx_suspensions_status ON student_suspensions(status);

-- 7. SEED DỮ LIỆU MẪU CLASSROOMS
INSERT INTO classrooms (code, campus, room_type, capacity, equipment_tags, status) VALUES
    ('CG-P201', 'CAU_GIAY', 'OFFLINE', 35, '["PROJECTOR", "SOUND_SYSTEM", "AIR_CONDITIONER"]', 'AVAILABLE'),
    ('CG-P202', 'CAU_GIAY', 'HYBRID', 30, '["CAMERA_360", "PROJECTOR", "SOUND_SYSTEM", "MIC_WIRELESS"]', 'AVAILABLE'),
    ('BK-P301', 'BACH_KHOA', 'OFFLINE', 40, '["PROJECTOR", "SOUND_SYSTEM", "AIR_CONDITIONER"]', 'AVAILABLE'),
    ('BK-P302', 'BACH_KHOA', 'ONLINE', 100, '["LIVEKIT_SERVER", "RECORDING_BOT"]', 'AVAILABLE')
ON CONFLICT (code) DO NOTHING;
