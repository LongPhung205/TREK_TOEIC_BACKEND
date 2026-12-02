-- =========================================================================
-- V5: Add multilingual fields for Course and Class content localization
-- =========================================================================

-- 1. Thêm cột tên tiếng Anh cho bảng course và course_class
ALTER TABLE course ADD COLUMN IF NOT EXISTS course_name_en VARCHAR(200) NULL;
ALTER TABLE course_class ADD COLUMN IF NOT EXISTS class_name_en VARCHAR(150) NULL;

-- 2. Cập nhật dữ liệu tiếng Anh chuẩn cho 4 khóa học mẫu hiện có
UPDATE course
SET course_name_en = 'TOEIC 450+ Foundation - Basic English Mastery'
WHERE course_code = 'TOEIC_450_FOUNDATION';

UPDATE course
SET course_name_en = 'TOEIC 650+ Breakthrough - Guaranteed Score'
WHERE course_code = 'TOEIC_650_BREAKTHROUGH';

UPDATE course
SET course_name_en = 'TOEIC 800+ Master - Advanced Intensive Strategies'
WHERE course_code = 'TOEIC_800_MASTER';

UPDATE course
SET course_name_en = '30-Day Intensive TOEIC Practice & Test-Solving'
WHERE course_code = 'TOEIC_PRACTICE_FAST';

-- 3. Cập nhật dữ liệu tiếng Anh cho các lớp học hiện có
UPDATE course_class
SET class_name_en = 'TOEIC 450+ K25 Online Live Class'
WHERE class_code = 'TOEIC450_K25_ONLINE';

UPDATE course_class
SET class_name_en = 'TOEIC 450+ K26 Offline Cau Giay Campus'
WHERE class_code = 'TOEIC450_K26_OFFLINE';

UPDATE course_class
SET class_name_en = 'TOEIC 650+ K18 Online VIP Class'
WHERE class_code = 'TOEIC650_K18_ONLINE';

UPDATE course_class
SET class_name_en = 'TOEIC 650+ K19 Offline Bach Khoa Campus'
WHERE class_code = 'TOEIC650_K19_OFFLINE';

UPDATE course_class
SET class_name_en = 'Master 800+ K10 Intensive Weekend Class'
WHERE class_code = 'TOEIC800_K10_ONLINE';

UPDATE course_class
SET class_name_en = 'Fast-Track Practice K05 Online Evening'
WHERE class_code = 'TOEICFAST_K05_ONLINE';

-- 4. Đảm bảo fallback an toàn nếu có bản ghi khác chưa có tên tiếng Anh
UPDATE course SET course_name_en = course_name WHERE course_name_en IS NULL;
UPDATE course_class SET class_name_en = class_name WHERE class_name_en IS NULL;

