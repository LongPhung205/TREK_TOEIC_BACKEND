-- ===================================================================
-- Migration: V13__create_exam_management_tables.sql
-- Description: Creates exam management (FC_quanlyde) tables:
--              question_passages, questions, tests,
--              test_questions, question_import_batches
-- ===================================================================

-- 1. question_passages: Bài đọc / đoạn hội thoại chùm (Part 3, 4, 6, 7)
CREATE TABLE IF NOT EXISTS question_passages (
    id BIGSERIAL PRIMARY KEY,
    passage_code VARCHAR(100) UNIQUE,
    part_number SMALLINT NOT NULL,
    passage_title VARCHAR(255),
    passage_text TEXT,
    audio_url VARCHAR(500),
    image_urls JSONB,
    passage_type VARCHAR(30) DEFAULT 'ARTICLE',
    created_by BIGINT REFERENCES account(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_passage_part CHECK (part_number BETWEEN 1 AND 7)
);

-- 2. questions: Ngân hàng câu hỏi trắc nghiệm TOEIC
CREATE TABLE IF NOT EXISTS questions (
    id BIGSERIAL PRIMARY KEY,
    question_code VARCHAR(100) UNIQUE NOT NULL,
    passage_id BIGINT REFERENCES question_passages(id) ON DELETE SET NULL,
    part_number SMALLINT NOT NULL,
    question_number_in_part SMALLINT,
    question_text TEXT,
    audio_url VARCHAR(500),
    image_url VARCHAR(500),
    option_a VARCHAR(500),
    option_b VARCHAR(500),
    option_c VARCHAR(500),
    option_d VARCHAR(500),
    correct_option CHAR(1) NOT NULL,
    difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    question_type VARCHAR(150),
    topic_tag VARCHAR(100),
    target_score_range VARCHAR(50),
    explanation TEXT NOT NULL,
    transcript TEXT,
    created_by BIGINT REFERENCES account(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_question_part CHECK (part_number BETWEEN 1 AND 7),
    CONSTRAINT chk_correct_option CHECK (correct_option IN ('A', 'B', 'C', 'D')),
    CONSTRAINT chk_difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD'))
);

-- 3. tests: Đề thi TOEIC
CREATE TABLE IF NOT EXISTS tests (
    id BIGSERIAL PRIMARY KEY,
    test_code VARCHAR(100) UNIQUE NOT NULL,
    title VARCHAR(255) NOT NULL,
    title_vi VARCHAR(255),
    test_type VARCHAR(30) NOT NULL DEFAULT 'FULL_TEST',
    target_part SMALLINT,
    total_questions SMALLINT NOT NULL DEFAULT 200,
    duration_minutes SMALLINT NOT NULL DEFAULT 120,
    target_score SMALLINT,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    created_by BIGINT REFERENCES account(id) ON DELETE SET NULL,
    approved_by BIGINT REFERENCES account(id) ON DELETE SET NULL,
    rejection_reason TEXT,
    series VARCHAR(100),
    test_number SMALLINT,
    audio_full_url VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_at TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_test_type CHECK (test_type IN ('FULL_TEST', 'MINI_TEST', 'SKILL_PRACTICE', 'ENTRANCE_TEST')),
    CONSTRAINT chk_test_status CHECK (status IN ('DRAFT', 'PENDING_REVIEW', 'APPROVED', 'REJECTED', 'ARCHIVED', 'PUBLISHED'))
);

-- 4. test_questions: Liên kết câu hỏi vào đề thi kèm thứ tự hiển thị
CREATE TABLE IF NOT EXISTS test_questions (
    id BIGSERIAL PRIMARY KEY,
    test_id BIGINT NOT NULL REFERENCES tests(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    display_order SMALLINT NOT NULL,
    section VARCHAR(20) NOT NULL DEFAULT 'LISTENING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_test_question UNIQUE (test_id, question_id),
    CONSTRAINT uq_test_display_order UNIQUE (test_id, display_order),
    CONSTRAINT chk_section CHECK (section IN ('LISTENING', 'READING'))
);

-- 5. question_import_batches: Lịch sử import dữ liệu đề thi
CREATE TABLE IF NOT EXISTS question_import_batches (
    id BIGSERIAL PRIMARY KEY,
    batch_code VARCHAR(100) UNIQUE NOT NULL,
    file_name VARCHAR(255),
    source_type VARCHAR(20) NOT NULL DEFAULT 'JSON',
    series VARCHAR(100),
    test_number SMALLINT,
    total_rows INT NOT NULL DEFAULT 0,
    successful_rows INT NOT NULL DEFAULT 0,
    failed_rows INT NOT NULL DEFAULT 0,
    error_log TEXT,
    imported_by BIGINT REFERENCES account(id) ON DELETE SET NULL,
    imported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_source_type CHECK (source_type IN ('JSON', 'EXCEL'))
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_questions_part_difficulty ON questions(part_number, difficulty);
CREATE INDEX IF NOT EXISTS idx_questions_passage ON questions(passage_id);
CREATE INDEX IF NOT EXISTS idx_questions_is_deleted ON questions(is_deleted);
CREATE INDEX IF NOT EXISTS idx_tests_status ON tests(status);
CREATE INDEX IF NOT EXISTS idx_tests_series ON tests(series);
CREATE INDEX IF NOT EXISTS idx_test_questions_test ON test_questions(test_id);
CREATE INDEX IF NOT EXISTS idx_test_questions_order ON test_questions(test_id, display_order);
CREATE INDEX IF NOT EXISTS idx_question_passages_part ON question_passages(part_number);
