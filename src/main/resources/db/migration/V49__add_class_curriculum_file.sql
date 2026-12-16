ALTER TABLE course_class
  ADD COLUMN IF NOT EXISTS curriculum_file_name VARCHAR (255),
  ADD COLUMN IF NOT EXISTS curriculum_file_url VARCHAR (1000),
  ADD COLUMN IF NOT EXISTS curriculum_file_size BIGINT,
  ADD COLUMN IF NOT EXISTS curriculum_file_updated_at TIMESTAMP;
