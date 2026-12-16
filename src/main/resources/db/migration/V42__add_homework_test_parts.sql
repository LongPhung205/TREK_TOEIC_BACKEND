CREATE TABLE IF NOT EXISTS homework_assignment_test_parts
(
  assignment_id
  BIGINT
  NOT
  NULL
  REFERENCES
  homework_assignments
(
  id
) ON DELETE CASCADE,
  test_id BIGINT NOT NULL REFERENCES tests
(
  id
)
  ON DELETE RESTRICT,
  part_number SMALLINT NOT NULL CHECK
(
  part_number
  BETWEEN
  1
  AND
  7
),
  selection_order INTEGER NOT NULL,
  PRIMARY KEY
(
  assignment_id,
  test_id,
  part_number
),
  CONSTRAINT uq_homework_test_part_order UNIQUE
(
  assignment_id,
  selection_order
)
  );

CREATE INDEX IF NOT EXISTS idx_homework_test_parts_test_id ON homework_assignment_test_parts(test_id);
