-- ===================================================================
-- Migration: V12__create_virtual_classroom_tables.sql
-- Description: Creates virtual classroom (LiveKit) tables:
--              live_rooms, room_participants, room_recordings,
--              room_chat_messages, live_toeic_quizzes, live_toeic_quiz_answers,
--              and extends class_attendances with attendance_type and LEFT_EARLY.
-- ===================================================================

-- 1. Mở rộng class_attendances để nhận kết quả điểm danh online
ALTER TABLE class_attendances
    DROP CONSTRAINT IF EXISTS chk_attendance_status;

ALTER TABLE class_attendances
    ADD CONSTRAINT chk_attendance_status CHECK (
        status IN ('PRESENT', 'ABSENT', 'EXCUSED', 'LATE', 'LEFT_EARLY', 'ABSENT_UNEXCUSED', 'ABSENT_EXCUSED')
    );

ALTER TABLE class_attendances
    ADD COLUMN IF NOT EXISTS attendance_type VARCHAR(10) NOT NULL DEFAULT 'MANUAL';

ALTER TABLE class_attendances
    DROP CONSTRAINT IF EXISTS chk_attendance_type;

ALTER TABLE class_attendances
    ADD CONSTRAINT chk_attendance_type CHECK (
        attendance_type IN ('MANUAL', 'ONLINE')
    );

-- 2. live_rooms: Phiên phòng học LiveKit (1-1 với scheduled_sessions)
CREATE TABLE IF NOT EXISTS live_rooms (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL UNIQUE REFERENCES scheduled_sessions(id) ON DELETE CASCADE,
    livekit_room_name VARCHAR(100) NOT NULL UNIQUE,
    room_sid VARCHAR(100),
    host_user_id BIGINT NOT NULL REFERENCES account(id),
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    is_recording BOOLEAN NOT NULL DEFAULT FALSE,
    active_feature VARCHAR(50) NOT NULL DEFAULT 'NONE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMP
);

-- 3. room_participants: Nhật ký & điểm danh thực tế (1 dòng per user per phòng)
CREATE TABLE IF NOT EXISTS room_participants (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES live_rooms(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES account(id),
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    first_join_time TIMESTAMP NOT NULL,
    last_leave_time TIMESTAMP,
    total_duration_seconds INT NOT NULL DEFAULT 0,
    attendance_status VARCHAR(30) NOT NULL DEFAULT 'PRESENT',
    note TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_room_participant UNIQUE (room_id, user_id),
    CONSTRAINT chk_participant_status CHECK (
        attendance_status IN ('PRESENT', 'LATE', 'LEFT_EARLY', 'ABSENT', 'ABSENT_UNEXCUSED', 'ABSENT_EXCUSED')
    )
);

-- 4. room_recordings: Bản ghi video bài học (Client MediaRecorder -> MinIO)
CREATE TABLE IF NOT EXISTS room_recordings (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES live_rooms(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(500),
    file_size_bytes BIGINT DEFAULT 0,
    duration_seconds INT DEFAULT 0,
    status VARCHAR(30) NOT NULL DEFAULT 'UPLOADING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_recording_status CHECK (status IN ('UPLOADING', 'READY', 'ERROR'))
);

-- 5. room_chat_messages: Chat và chia sẻ tài liệu trong phòng học
CREATE TABLE IF NOT EXISTS room_chat_messages (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES live_rooms(id) ON DELETE CASCADE,
    sender_id BIGINT NOT NULL REFERENCES account(id),
    sender_name VARCHAR(100) NOT NULL,
    message_type VARCHAR(20) NOT NULL DEFAULT 'TEXT',
    content TEXT NOT NULL,
    attachment_url VARCHAR(500),
    sent_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_message_type CHECK (message_type IN ('TEXT', 'FILE', 'SYSTEM', 'RAISE_HAND'))
);

-- 6. live_toeic_quizzes: Phiên trắc nghiệm TOEIC nhanh
CREATE TABLE IF NOT EXISTS live_toeic_quizzes (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES live_rooms(id) ON DELETE CASCADE,
    part_number SMALLINT NOT NULL DEFAULT 1,
    question_text TEXT,
    audio_url VARCHAR(500),
    option_a VARCHAR(255),
    option_b VARCHAR(255),
    option_c VARCHAR(255),
    option_d VARCHAR(255),
    correct_option CHAR(1) NOT NULL DEFAULT 'A',
    quiz_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_quiz_status CHECK (quiz_status IN ('ACTIVE', 'CLOSED'))
);

-- 7. live_toeic_quiz_answers: Câu trả lời học viên (1 lần per student per quiz)
CREATE TABLE IF NOT EXISTS live_toeic_quiz_answers (
    id BIGSERIAL PRIMARY KEY,
    quiz_id BIGINT NOT NULL REFERENCES live_toeic_quizzes(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES account(id),
    chosen_option CHAR(1) NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    answered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_quiz_student_answer UNIQUE (quiz_id, student_id)
);

-- Indexes
CREATE INDEX IF NOT EXISTS idx_live_rooms_session ON live_rooms(session_id);
CREATE INDEX IF NOT EXISTS idx_room_participants_room ON room_participants(room_id);
CREATE INDEX IF NOT EXISTS idx_room_participants_user ON room_participants(user_id);
CREATE INDEX IF NOT EXISTS idx_room_chat_room ON room_chat_messages(room_id, sent_at DESC);
CREATE INDEX IF NOT EXISTS idx_quiz_answers_quiz ON live_toeic_quiz_answers(quiz_id);

