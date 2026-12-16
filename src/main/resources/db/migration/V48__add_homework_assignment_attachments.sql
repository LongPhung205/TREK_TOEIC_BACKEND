CREATE TABLE IF NOT EXISTS homework_assignment_attachments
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
  file_name VARCHAR
(
  255
) NOT NULL,
  file_url VARCHAR
(
  1000
) NOT NULL,
  attachment_type VARCHAR
(
  20
) NOT NULL CHECK
(
  attachment_type
  IN
(
  'MATERIAL',
  'ANSWER_KEY'
)),
  selection_order INTEGER NOT NULL,
  PRIMARY KEY
(
  assignment_id,
  selection_order
)
  );

CREATE INDEX IF NOT EXISTS idx_homework_assignment_attachments_type
  ON homework_assignment_attachments(assignment_id, attachment_type);
