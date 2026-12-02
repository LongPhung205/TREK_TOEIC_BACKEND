ALTER TABLE test_attempts DROP CONSTRAINT IF EXISTS chk_attempt_mode;
ALTER TABLE test_attempts
    ADD CONSTRAINT chk_attempt_mode
        CHECK (mode IN ('FULL_TEST', 'PRACTICE_WRONG', 'PRACTICE_PART', 'PRACTICE_REMEDIATION'));
