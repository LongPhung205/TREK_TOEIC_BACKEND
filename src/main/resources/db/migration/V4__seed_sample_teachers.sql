-- ==============================================================================
-- V4: THÊM DỮ LIỆU MẪU GIẢNG VIÊN VÀ GẮN GIẢNG VIÊN PHỤ TRÁCH LỚP HỌC
-- ==============================================================================

-- 1. TẠO TÀI KHOẢN GIẢNG VIÊN (ROLE_ID = 3: TEACHER)
INSERT INTO account (id, email, phone_number, password_hash, role_id, status_account, created_at, updated_at, is_deleted)
VALUES 
    (101, 'teacher.phuong@trektoeic.com', '0911223344', '$2a$10$xTjonTlbt0D7b.ZPPxLP3u4WcVnAgshH83I1DhIVrynbpbWI6RiIy', 3, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (102, 'teacher.yen@trektoeic.com', '0922334455', '$2a$10$xTjonTlbt0D7b.ZPPxLP3u4WcVnAgshH83I1DhIVrynbpbWI6RiIy', 3, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (103, 'teacher.duc@trektoeic.com', '0933445566', '$2a$10$xTjonTlbt0D7b.ZPPxLP3u4WcVnAgshH83I1DhIVrynbpbWI6RiIy', 3, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (email) DO NOTHING;

-- 2. HỒ SƠ CÁ NHÂN GIẢNG VIÊN (USER_PROFILE)
INSERT INTO user_profile (account_id, full_name, gender, bio, updated_at)
VALUES 
    (101, 'Cô Mai Phương', 'FEMALE', 'Trưởng ban chuyên môn TOEIC 990/990, 8 năm kinh nghiệm giảng dạy TOEIC chuyên sâu', CURRENT_TIMESTAMP),
    (102, 'Cô Hoàng Yến', 'FEMALE', 'Giảng viên TOEIC 965/990, Chuyên gia kỹ thuật luyện phản xạ Part 3-4 & Ngữ pháp ETS', CURRENT_TIMESTAMP),
    (103, 'Thầy Minh Đức', 'MALE', 'Giảng viên TOEIC 980/990, Huấn luyện viên lấy gốc và bứt phá điểm số 650+ cấp tốc', CURRENT_TIMESTAMP)
ON CONFLICT (account_id) DO UPDATE SET 
    full_name = EXCLUDED.full_name,
    gender = EXCLUDED.gender,
    bio = EXCLUDED.bio;

-- 3. HỒ SƠ NĂNG LỰC GIẢNG VIÊN (TEACHER_PROFILE)
INSERT INTO teacher_profile (account_id, teacher_code, specialization, toeic_score, experience_years, certificate_details, updated_at)
VALUES 
    (101, 'GV_PHUONG_990', 'TOEIC Listening & Reading 990+, Trưởng ban Chuyên môn', 990, 8, 'TOEIC ETS Official 990/990, TESOL International Certificate', CURRENT_TIMESTAMP),
    (102, 'GV_YEN_965', 'TOEIC Chuyên Sâu 750+, Ngữ pháp ETS Cấp Tốc', 965, 5, 'TOEIC ETS Official 965/990, Cử nhân Sư phạm Tiếng Anh ULIS', CURRENT_TIMESTAMP),
    (103, 'GV_DUC_980', 'TOEIC Nền Tảng 450-650, Luyện Phản Xạ Nghe', 980, 6, 'TOEIC ETS Official 980/990, CELTA Certificate', CURRENT_TIMESTAMP)
ON CONFLICT (account_id) DO UPDATE SET 
    teacher_code = EXCLUDED.teacher_code,
    specialization = EXCLUDED.specialization,
    toeic_score = EXCLUDED.toeic_score,
    experience_years = EXCLUDED.experience_years;

-- 4. PHÂN CÔNG GIẢNG VIÊN PHỤ TRÁCH CÁC LỚP HỌC HIỆN CÓ
UPDATE course_class SET teacher_id = 103 WHERE class_code IN ('TOEIC450_K25_ONLINE', 'TOEIC450_K26_OFFLINE');
UPDATE course_class SET teacher_id = 102 WHERE class_code IN ('TOEIC650_K18_ONLINE', 'TOEIC650_K19_OFFLINE');
UPDATE course_class SET teacher_id = 101 WHERE class_code IN ('TOEIC800_K10_ONLINE', 'TOEICFAST_K05_ONLINE');

-- Đảm bảo sequence account_id không bị xung đột
SELECT setval('account_id_seq', (SELECT MAX(id) FROM account));

