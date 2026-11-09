-- ===================================================================
-- V8: ADD BANNER_URL TO COURSE_CLASS (Ảnh riêng biệt cho từng lớp học)
-- ===================================================================

ALTER TABLE course_class ADD COLUMN IF NOT EXISTS banner_url VARCHAR(500) NULL;

