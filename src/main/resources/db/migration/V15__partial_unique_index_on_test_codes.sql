-- ===================================================================
-- Migration: V15__partial_unique_index_on_test_codes.sql
-- Description: Convert test_code and passage_code unique constraints
--              to partial unique indexes (ignoring soft-deleted rows)
-- ===================================================================

-- 1. Free up test_code for existing soft-deleted tests
UPDATE tests
SET test_code = test_code || '_DELETED_' || id
WHERE is_deleted = TRUE AND test_code NOT LIKE '%_DELETED_%';

-- 2. Drop global unique constraint on tests(test_code)
ALTER TABLE tests DROP CONSTRAINT IF EXISTS tests_test_code_key;

-- 3. Create partial unique index on tests(test_code) where is_deleted = false
CREATE UNIQUE INDEX IF NOT EXISTS uq_tests_active_test_code ON tests (test_code) WHERE is_deleted = FALSE;

-- 4. Free up passage_code for existing soft-deleted passages
UPDATE question_passages
SET passage_code = passage_code || '_DELETED_' || id
WHERE is_deleted = TRUE AND passage_code NOT LIKE '%_DELETED_%';

-- 5. Drop global unique constraint on question_passages(passage_code)
ALTER TABLE question_passages DROP CONSTRAINT IF EXISTS question_passages_passage_code_key;

-- 6. Create partial unique index on question_passages(passage_code) where is_deleted = false
CREATE UNIQUE INDEX IF NOT EXISTS uq_passages_active_passage_code ON question_passages (passage_code) WHERE is_deleted = FALSE;
