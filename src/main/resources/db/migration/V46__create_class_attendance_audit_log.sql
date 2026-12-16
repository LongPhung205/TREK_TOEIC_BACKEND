CREATE TABLE class_attendance_audits
(
  id              BIGSERIAL PRIMARY KEY,
  attendance_id   BIGINT      NOT NULL REFERENCES class_attendances (id) ON DELETE CASCADE,
  course_class_id BIGINT      NOT NULL REFERENCES course_class (id) ON DELETE CASCADE,
  student_id      BIGINT      NOT NULL REFERENCES account (id) ON DELETE CASCADE,
  actor_id        BIGINT      REFERENCES account (id) ON DELETE SET NULL,
  session_order   INT         NOT NULL,
  action          VARCHAR(16) NOT NULL CHECK (action IN ('CREATED', 'UPDATED')
) ,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    previous_notes TEXT,
    new_notes TEXT,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_class_attendance_audit_history
  ON class_attendance_audits (course_class_id, session_order, changed_at DESC, id DESC);

CREATE INDEX idx_class_attendance_audit_student
  ON class_attendance_audits (student_id, changed_at DESC);
