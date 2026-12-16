CREATE TABLE IF NOT EXISTS homework_assignment_questions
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
  question_id BIGINT NOT NULL REFERENCES questions
(
  id
)
  ON DELETE RESTRICT,
  selection_order INTEGER NOT NULL,
  PRIMARY KEY
(
  assignment_id,
  question_id
),
  CONSTRAINT uq_homework_question_order UNIQUE
(
  assignment_id,
  selection_order
)
  );

CREATE INDEX IF NOT EXISTS idx_homework_assignment_questions_question_id
  ON homework_assignment_questions(question_id);
