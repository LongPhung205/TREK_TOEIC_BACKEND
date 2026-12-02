-- ===================================================================
-- Migration: V17__create_online_exam_attempts_and_score_table.sql
-- Description: Creates online exam taking tables (FC_thitructuyen):
--              test_attempts, test_answers, toeic_score_table
--              and seeds official ETS TOEIC score conversion scale
-- ===================================================================

-- 1. test_attempts: Lưu lượt thi của học viên
CREATE TABLE IF NOT EXISTS test_attempts (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    test_id BIGINT NOT NULL REFERENCES tests(id) ON DELETE CASCADE,
    mode VARCHAR(20) NOT NULL DEFAULT 'FULL_TEST',
    practice_question_ids TEXT,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMP,
    time_spent_seconds INT,
    listening_correct INT,
    reading_correct INT,
    listening_score INT,
    reading_score INT,
    total_score INT,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_attempt_mode CHECK (mode IN ('FULL_TEST', 'PRACTICE_WRONG')),
    CONSTRAINT chk_attempt_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED', 'ABANDONED'))
);

CREATE INDEX IF NOT EXISTS idx_test_attempts_account ON test_attempts(account_id);
CREATE INDEX IF NOT EXISTS idx_test_attempts_test ON test_attempts(test_id);
CREATE INDEX IF NOT EXISTS idx_test_attempts_status ON test_attempts(status);
CREATE INDEX IF NOT EXISTS idx_test_attempts_account_status ON test_attempts(account_id, status);

-- 2. test_answers: Chi tiết đáp án từng câu của thí sinh
CREATE TABLE IF NOT EXISTS test_answers (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL REFERENCES test_attempts(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    selected_option VARCHAR(1),
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    is_flagged BOOLEAN NOT NULL DEFAULT FALSE,
    answered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_attempt_question UNIQUE (attempt_id, question_id),
    CONSTRAINT chk_selected_option CHECK (selected_option IS NULL OR selected_option IN ('A', 'B', 'C', 'D'))
);

CREATE INDEX IF NOT EXISTS idx_test_answers_attempt ON test_answers(attempt_id);
CREATE INDEX IF NOT EXISTS idx_test_answers_question ON test_answers(question_id);

-- 3. toeic_score_table: Bảng quy đổi thang điểm TOEIC chuẩn (10 - 990)
CREATE TABLE IF NOT EXISTS toeic_score_table (
    id BIGSERIAL PRIMARY KEY,
    section VARCHAR(10) NOT NULL,
    correct_count INT NOT NULL,
    scaled_score INT NOT NULL,
    CONSTRAINT uq_section_correct UNIQUE(section, correct_count),
    CONSTRAINT chk_score_section CHECK (section IN ('LISTENING', 'READING')),
    CONSTRAINT chk_correct_count CHECK (correct_count BETWEEN 0 AND 100),
    CONSTRAINT chk_scaled_score CHECK (scaled_score BETWEEN 5 AND 495)
);

CREATE INDEX IF NOT EXISTS idx_score_table_lookup ON toeic_score_table(section, correct_count);

-- 4. Seed dữ liệu 202 bản ghi chuẩn ETS (101 Listening + 101 Reading)
INSERT INTO toeic_score_table (section, correct_count, scaled_score) VALUES
-- LISTENING: 0 -> 100 (101 rows)
('LISTENING', 0, 5), ('LISTENING', 1, 5), ('LISTENING', 2, 5),
('LISTENING', 3, 10), ('LISTENING', 4, 15), ('LISTENING', 5, 20),
('LISTENING', 6, 25), ('LISTENING', 7, 30), ('LISTENING', 8, 35),
('LISTENING', 9, 40), ('LISTENING', 10, 40), ('LISTENING', 11, 45),
('LISTENING', 12, 50), ('LISTENING', 13, 55), ('LISTENING', 14, 60),
('LISTENING', 15, 60), ('LISTENING', 16, 65), ('LISTENING', 17, 70),
('LISTENING', 18, 70), ('LISTENING', 19, 75), ('LISTENING', 20, 80),
('LISTENING', 21, 80), ('LISTENING', 22, 85), ('LISTENING', 23, 90),
('LISTENING', 24, 90), ('LISTENING', 25, 95), ('LISTENING', 26, 100),
('LISTENING', 27, 100), ('LISTENING', 28, 105), ('LISTENING', 29, 110),
('LISTENING', 30, 110), ('LISTENING', 31, 115), ('LISTENING', 32, 120),
('LISTENING', 33, 125), ('LISTENING', 34, 130), ('LISTENING', 35, 135),
('LISTENING', 36, 140), ('LISTENING', 37, 145), ('LISTENING', 38, 150),
('LISTENING', 39, 155), ('LISTENING', 40, 160), ('LISTENING', 41, 165),
('LISTENING', 42, 170), ('LISTENING', 43, 175), ('LISTENING', 44, 180),
('LISTENING', 45, 185), ('LISTENING', 46, 190), ('LISTENING', 47, 195),
('LISTENING', 48, 200), ('LISTENING', 49, 205), ('LISTENING', 50, 210),
('LISTENING', 51, 215), ('LISTENING', 52, 220), ('LISTENING', 53, 225),
('LISTENING', 54, 230), ('LISTENING', 55, 235), ('LISTENING', 56, 245),
('LISTENING', 57, 250), ('LISTENING', 58, 255), ('LISTENING', 59, 260),
('LISTENING', 60, 265), ('LISTENING', 61, 270), ('LISTENING', 62, 280),
('LISTENING', 63, 285), ('LISTENING', 64, 290), ('LISTENING', 65, 295),
('LISTENING', 66, 300), ('LISTENING', 67, 310), ('LISTENING', 68, 315),
('LISTENING', 69, 320), ('LISTENING', 70, 325), ('LISTENING', 71, 335),
('LISTENING', 72, 340), ('LISTENING', 73, 345), ('LISTENING', 74, 350),
('LISTENING', 75, 360), ('LISTENING', 76, 365), ('LISTENING', 77, 375),
('LISTENING', 78, 380), ('LISTENING', 79, 390), ('LISTENING', 80, 395),
('LISTENING', 81, 400), ('LISTENING', 82, 410), ('LISTENING', 83, 415),
('LISTENING', 84, 420), ('LISTENING', 85, 430), ('LISTENING', 86, 435),
('LISTENING', 87, 440), ('LISTENING', 88, 445), ('LISTENING', 89, 450),
('LISTENING', 90, 455), ('LISTENING', 91, 460), ('LISTENING', 92, 465),
('LISTENING', 93, 465), ('LISTENING', 94, 470), ('LISTENING', 95, 475),
('LISTENING', 96, 480), ('LISTENING', 97, 485), ('LISTENING', 98, 490),
('LISTENING', 99, 495), ('LISTENING', 100, 495),
-- READING: 0 -> 100 (101 rows)
('READING', 0, 5), ('READING', 1, 5), ('READING', 2, 5),
('READING', 3, 5), ('READING', 4, 5), ('READING', 5, 10),
('READING', 6, 15), ('READING', 7, 20), ('READING', 8, 25),
('READING', 9, 30), ('READING', 10, 35), ('READING', 11, 40),
('READING', 12, 45), ('READING', 13, 50), ('READING', 14, 50),
('READING', 15, 55), ('READING', 16, 60), ('READING', 17, 60),
('READING', 18, 65), ('READING', 19, 70), ('READING', 20, 70),
('READING', 21, 75), ('READING', 22, 80), ('READING', 23, 80),
('READING', 24, 85), ('READING', 25, 90), ('READING', 26, 90),
('READING', 27, 95), ('READING', 28, 100), ('READING', 29, 100),
('READING', 30, 105), ('READING', 31, 110), ('READING', 32, 115),
('READING', 33, 120), ('READING', 34, 125), ('READING', 35, 130),
('READING', 36, 135), ('READING', 37, 140), ('READING', 38, 145),
('READING', 39, 150), ('READING', 40, 155), ('READING', 41, 160),
('READING', 42, 165), ('READING', 43, 170), ('READING', 44, 175),
('READING', 45, 180), ('READING', 46, 185), ('READING', 47, 190),
('READING', 48, 195), ('READING', 49, 200), ('READING', 50, 205),
('READING', 51, 210), ('READING', 52, 215), ('READING', 53, 220),
('READING', 54, 230), ('READING', 55, 235), ('READING', 56, 240),
('READING', 57, 245), ('READING', 58, 250), ('READING', 59, 255),
('READING', 60, 265), ('READING', 61, 270), ('READING', 62, 275),
('READING', 63, 280), ('READING', 64, 290), ('READING', 65, 295),
('READING', 66, 300), ('READING', 67, 310), ('READING', 68, 315),
('READING', 69, 320), ('READING', 70, 330), ('READING', 71, 335),
('READING', 72, 345), ('READING', 73, 350), ('READING', 74, 355),
('READING', 75, 365), ('READING', 76, 370), ('READING', 77, 380),
('READING', 78, 385), ('READING', 79, 390), ('READING', 80, 400),
('READING', 81, 405), ('READING', 82, 410), ('READING', 83, 420),
('READING', 84, 425), ('READING', 85, 430), ('READING', 86, 435),
('READING', 87, 445), ('READING', 88, 450), ('READING', 89, 455),
('READING', 90, 455), ('READING', 91, 460), ('READING', 92, 465),
('READING', 93, 465), ('READING', 94, 470), ('READING', 95, 475),
('READING', 96, 480), ('READING', 97, 485), ('READING', 98, 490),
('READING', 99, 495), ('READING', 100, 495)
ON CONFLICT (section, correct_count) DO NOTHING;
