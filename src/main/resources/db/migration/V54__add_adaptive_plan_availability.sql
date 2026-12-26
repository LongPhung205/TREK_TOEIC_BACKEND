ALTER TABLE remediation_plan_days ADD COLUMN scheduled_start_at TIMESTAMP NULL, ADD COLUMN duration_minutes INTEGER NULL;
CREATE TABLE remediation_plan_availability_slots (
    id BIGSERIAL PRIMARY KEY,
    plan_id BIGINT NOT NULL REFERENCES remediation_plans(id) ON DELETE CASCADE,
    day_of_week VARCHAR(16) NOT NULL,
    start_time TIME NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 15 AND 480),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX idx_remediation_plan_availability_plan ON remediation_plan_availability_slots(plan_id);
