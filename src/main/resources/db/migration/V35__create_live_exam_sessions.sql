CREATE TABLE live_exam_sessions (
    id BIGSERIAL PRIMARY KEY,
    room_id BIGINT NOT NULL REFERENCES live_rooms(id) ON DELETE CASCADE,
    test_id BIGINT NOT NULL REFERENCES tests(id) ON DELETE RESTRICT,
    created_by BIGINT NOT NULL REFERENCES account(id) ON DELETE RESTRICT,
    mode VARCHAR(20) NOT NULL CHECK (mode IN ('FULL_TEST', 'PRACTICE_PART')),
    parts VARCHAR(32),
    started_at TIMESTAMP NOT NULL,
    deadline_at TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_live_exam_deadline CHECK (deadline_at > started_at),
    CONSTRAINT chk_live_exam_parts CHECK (mode <> 'PRACTICE_PART' OR parts IS NOT NULL)
);

CREATE INDEX idx_live_exam_sessions_room_status ON live_exam_sessions(room_id, status, started_at DESC);

ALTER TABLE test_attempts
    ADD COLUMN live_exam_session_id BIGINT REFERENCES live_exam_sessions(id) ON DELETE SET NULL;

CREATE INDEX idx_test_attempts_live_exam_session ON test_attempts(live_exam_session_id, status);
CREATE UNIQUE INDEX uq_test_attempt_live_session_account
    ON test_attempts(live_exam_session_id, account_id)
    WHERE live_exam_session_id IS NOT NULL;
