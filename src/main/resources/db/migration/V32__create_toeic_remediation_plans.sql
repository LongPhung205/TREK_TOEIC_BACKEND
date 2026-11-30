CREATE TABLE remediation_plans (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    baseline_attempt_id BIGINT NOT NULL REFERENCES test_attempts(id) ON DELETE CASCADE,
    target_days INT NOT NULL CHECK (target_days BETWEEN 1 AND 90),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_remediation_plans_account_status
    ON remediation_plans(account_id, status) WHERE is_deleted = FALSE;

CREATE TABLE remediation_plan_days (
    id BIGSERIAL PRIMARY KEY,
    plan_id BIGINT NOT NULL REFERENCES remediation_plans(id) ON DELETE CASCADE,
    day_number INT NOT NULL CHECK (day_number > 0),
    day_type VARCHAR(20) NOT NULL CHECK (day_type IN ('STUDY', 'FULL_TEST')),
    focus_part_number SMALLINT,
    focus_question_type VARCHAR(150),
    focus_topic_tag VARCHAR(100),
    focus_label VARCHAR(300) NOT NULL,
    attempt_id BIGINT UNIQUE REFERENCES test_attempts(id) ON DELETE SET NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED'
        CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED')),
    answered_count INT NOT NULL DEFAULT 0 CHECK (answered_count >= 0),
    correct_count INT NOT NULL DEFAULT 0 CHECK (correct_count >= 0),
    is_mastered BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_remediation_plan_day UNIQUE (plan_id, day_number)
);

CREATE INDEX idx_remediation_plan_days_plan_day
    ON remediation_plan_days(plan_id, day_number) WHERE is_deleted = FALSE;
