-- ===================================================================
-- Migration: V18__allow_practice_part_mode.sql
-- Description: Expand attempt mode check constraint to allow PRACTICE_PART
-- ===================================================================

ALTER TABLE test_attempts DROP CONSTRAINT IF EXISTS chk_attempt_mode;
ALTER TABLE test_attempts ADD CONSTRAINT chk_attempt_mode CHECK (mode IN ('FULL_TEST', 'PRACTICE_WRONG', 'PRACTICE_PART'));
