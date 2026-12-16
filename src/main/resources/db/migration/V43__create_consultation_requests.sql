CREATE TABLE IF NOT EXISTS consultation_requests
(
  id
  BIGSERIAL
  PRIMARY
  KEY,
  full_name
  VARCHAR
(
  150
) NOT NULL,
  phone VARCHAR
(
  30
) NOT NULL,
  social_link VARCHAR
(
  500
),
  school VARCHAR
(
  200
),
  purpose VARCHAR
(
  30
) NOT NULL,
  current_level VARCHAR
(
  30
) NOT NULL,
  target_score VARCHAR
(
  30
) NOT NULL,
  track_type VARCHAR
(
  30
) NOT NULL,
  contact_time VARCHAR
(
  30
) NOT NULL,
  status VARCHAR
(
  20
) NOT NULL DEFAULT 'PENDING',
  admin_note TEXT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  is_deleted BOOLEAN NOT NULL DEFAULT FALSE
  );

CREATE INDEX IF NOT EXISTS idx_consultation_requests_created_at
  ON consultation_requests (created_at DESC) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_consultation_requests_status
  ON consultation_requests (status) WHERE is_deleted = FALSE;
