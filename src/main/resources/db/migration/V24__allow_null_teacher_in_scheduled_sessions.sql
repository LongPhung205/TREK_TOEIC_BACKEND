-- V24: Cho phép teacher_id trong bảng scheduled_sessions có giá trị NULL khi lớp mới mở chưa được phân công giảng viên
ALTER TABLE scheduled_sessions ALTER COLUMN teacher_id DROP NOT NULL;
