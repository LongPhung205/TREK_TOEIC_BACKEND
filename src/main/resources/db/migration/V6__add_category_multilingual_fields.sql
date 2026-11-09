-- Migration V6: Add multilingual English field for course_category
ALTER TABLE course_category ADD COLUMN IF NOT EXISTS category_name_en VARCHAR(100);

-- Update seed data with English category names
UPDATE course_category 
SET category_name_en = 'TOEIC Foundation (Target 450 - 550+)'
WHERE category_code = 'TOEIC_FOUNDATION';

UPDATE course_category 
SET category_name_en = 'TOEIC Breakthrough (Target 650 - 750+)'
WHERE category_code = 'TOEIC_TARGET_650';

UPDATE course_category 
SET category_name_en = 'TOEIC Master (Target 800 - 990)'
WHERE category_code = 'TOEIC_INTENSIVE_800';
