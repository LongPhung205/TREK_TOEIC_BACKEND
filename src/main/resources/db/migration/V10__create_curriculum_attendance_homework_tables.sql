-- ===================================================================
-- V10__create_curriculum_attendance_homework_tables.sql
-- Module: FC_quanlykhoahoc_hocvien
-- Author: Phung Van Long
-- Description: Creates course_curriculums, class_attendances,
--              homework_assignments, student_homework_submissions,
--              student_evaluations tables, and adds academic risk
--              monitoring columns to course_enrollment.
-- ===================================================================

-- 1. BẢNG COURSE_CURRICULUMS (Lộ trình chi tiết từng buổi học của khóa học)
CREATE TABLE IF NOT EXISTS course_curriculums (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL REFERENCES course(id) ON DELETE CASCADE,
    session_order INT NOT NULL,
    lesson_title VARCHAR(255) NOT NULL,
    target_skills VARCHAR(100) NOT NULL,
    lesson_content TEXT,
    materials_url VARCHAR(500),
    audio_materials_url VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_course_session_order UNIQUE (course_id, session_order)
);

CREATE INDEX IF NOT EXISTS idx_curriculum_course_id ON course_curriculums(course_id);
CREATE INDEX IF NOT EXISTS idx_curriculum_session_order ON course_curriculums(session_order);

-- 2. BẢNG CLASS_ATTENDANCES (Sổ điểm danh chuyên cần theo ca học của lớp)
CREATE TABLE IF NOT EXISTS class_attendances (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES course_class(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    session_id BIGINT NULL REFERENCES scheduled_sessions(id) ON DELETE SET NULL,
    session_order INT NOT NULL,
    attendance_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PRESENT',
    notes TEXT,
    recorded_by BIGINT NULL REFERENCES account(id) ON DELETE SET NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_attendance_class_student_session UNIQUE (class_id, student_id, session_order),
    CONSTRAINT chk_attendance_status CHECK (status IN ('PRESENT', 'ABSENT', 'EXCUSED', 'LATE'))
);

CREATE INDEX IF NOT EXISTS idx_attendance_class_id ON class_attendances(class_id);
CREATE INDEX IF NOT EXISTS idx_attendance_student_id ON class_attendances(student_id);
CREATE INDEX IF NOT EXISTS idx_attendance_session_order ON class_attendances(session_order);
CREATE INDEX IF NOT EXISTS idx_attendance_date ON class_attendances(attendance_date);
CREATE INDEX IF NOT EXISTS idx_attendance_status ON class_attendances(status);

-- 3. BỔ SUNG CỘT THEO DÕI NGUY CƠ & CHUYÊN CẦN CHO BẢNG COURSE_ENROLLMENT
ALTER TABLE course_enrollment
    ADD COLUMN IF NOT EXISTS entry_test_score INT NULL,
    ADD COLUMN IF NOT EXISTS target_score INT NOT NULL DEFAULT 650,
    ADD COLUMN IF NOT EXISTS attendance_rate DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    ADD COLUMN IF NOT EXISTS homework_completion_rate DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    ADD COLUMN IF NOT EXISTS academic_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN IF NOT EXISTS risk_warning_level VARCHAR(30) NOT NULL DEFAULT 'NORMAL',
    ADD COLUMN IF NOT EXISTS risk_notes TEXT NULL;

CREATE INDEX IF NOT EXISTS idx_enrollment_academic_status ON course_enrollment(academic_status);
CREATE INDEX IF NOT EXISTS idx_enrollment_risk_level ON course_enrollment(risk_warning_level);

-- 4. BẢNG HOMEWORK_ASSIGNMENTS (Bài tập về nhà theo từng buổi học)
CREATE TABLE IF NOT EXISTS homework_assignments (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES course_class(id) ON DELETE CASCADE,
    teacher_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    curriculum_id BIGINT NULL REFERENCES course_curriculums(id) ON DELETE SET NULL,
    session_order INT NULL,
    title VARCHAR(255) NOT NULL,
    assignment_type VARCHAR(30) NOT NULL DEFAULT 'TOEIC_PRACTICE',
    test_id BIGINT NULL,
    due_date TIMESTAMP NOT NULL,
    allow_late_submission BOOLEAN NOT NULL DEFAULT TRUE,
    max_score INT NOT NULL DEFAULT 100,
    instructions TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_homework_assignment_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'CLOSED', 'ARCHIVED')),
    CONSTRAINT chk_homework_assignment_type CHECK (assignment_type IN ('TOEIC_PRACTICE', 'MINI_TEST', 'VOCABULARY_DRILL', 'CUSTOM_EXERCISE', 'QUIZ', 'ESSAY', 'AUDIO_RECORDING', 'MIXED'))
);

CREATE INDEX IF NOT EXISTS idx_hw_assignment_class_id ON homework_assignments(class_id);
CREATE INDEX IF NOT EXISTS idx_hw_assignment_teacher_id ON homework_assignments(teacher_id);
CREATE INDEX IF NOT EXISTS idx_hw_assignment_curriculum_id ON homework_assignments(curriculum_id);
CREATE INDEX IF NOT EXISTS idx_hw_assignment_due_date ON homework_assignments(due_date);
CREATE INDEX IF NOT EXISTS idx_hw_assignment_status ON homework_assignments(status);

-- 5. BẢNG STUDENT_HOMEWORK_SUBMISSIONS (Bài làm & Lời phê của học viên)
CREATE TABLE IF NOT EXISTS student_homework_submissions (
    id BIGSERIAL PRIMARY KEY,
    assignment_id BIGINT NOT NULL REFERENCES homework_assignments(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    submission_time TIMESTAMP NOT NULL,
    score DOUBLE PRECISION NULL,
    is_late BOOLEAN NOT NULL DEFAULT FALSE,
    submission_data TEXT NULL,
    teacher_feedback TEXT NULL,
    graded_by BIGINT NULL REFERENCES account(id) ON DELETE SET NULL,
    graded_at TIMESTAMP NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_assignment_student UNIQUE (assignment_id, student_id),
    CONSTRAINT chk_hw_submission_status CHECK (status IN ('SUBMITTED', 'GRADED', 'LATE', 'RESUBMIT_REQUESTED', 'EXCUSED'))
);

CREATE INDEX IF NOT EXISTS idx_hw_sub_assignment_id ON student_homework_submissions(assignment_id);
CREATE INDEX IF NOT EXISTS idx_hw_sub_student_id ON student_homework_submissions(student_id);
CREATE INDEX IF NOT EXISTS idx_hw_sub_status ON student_homework_submissions(status);

-- 6. BẢNG STUDENT_EVALUATIONS (Đánh giá định kỳ & đề xuất cải thiện năng lực)
CREATE TABLE IF NOT EXISTS student_evaluations (
    id BIGSERIAL PRIMARY KEY,
    class_id BIGINT NOT NULL REFERENCES course_class(id) ON DELETE CASCADE,
    student_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    teacher_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    evaluation_period VARCHAR(30) NOT NULL DEFAULT 'MID_TERM',
    listening_assessment TEXT NOT NULL,
    reading_assessment TEXT NOT NULL,
    attitude_assessment TEXT NOT NULL,
    recommended_action TEXT NOT NULL,
    evaluated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_eval_period CHECK (evaluation_period IN ('MID_TERM', 'FINAL', 'MONTHLY', 'ON_DEMAND'))
);

CREATE INDEX IF NOT EXISTS idx_eval_class_id ON student_evaluations(class_id);
CREATE INDEX IF NOT EXISTS idx_eval_student_id ON student_evaluations(student_id);
CREATE INDEX IF NOT EXISTS idx_eval_teacher_id ON student_evaluations(teacher_id);
CREATE INDEX IF NOT EXISTS idx_eval_period ON student_evaluations(evaluation_period);
