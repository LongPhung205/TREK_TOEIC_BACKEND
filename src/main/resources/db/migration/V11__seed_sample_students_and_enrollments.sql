-- ==============================================================================
-- V11: SEED HỌC VIÊN MẪU, GHI DANH LỚP HỌC VÀ DỮ LIỆU ĐIỂM DANH BAN ĐẦU
-- ==============================================================================

-- 1. TẠO TÀI KHOẢN HỌC VIÊN MẪU (ROLE_ID = 2: STUDENT)
INSERT INTO account (id, email, phone_number, password_hash, role_id, status_account, created_at, updated_at, is_deleted)
VALUES
    (201, 'nguyen.van.an@gmail.com', '0981112201', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (202, 'tran.thi.bich@gmail.com', '0981112202', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (203, 'le.hoang.nam@gmail.com', '0981112203', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (204, 'pham.minh.duc@gmail.com', '0981112204', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (205, 'hoang.thu.trang@gmail.com', '0981112205', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (206, 'vu.quoc.anh@gmail.com', '0981112206', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (207, 'dang.hai.yen@gmail.com', '0981112207', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (208, 'bui.thanh.tung@gmail.com', '0981112208', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (209, 'do.minh.chau@gmail.com', '0981112209', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (210, 'ngo.quang.huy@gmail.com', '0981112210', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (211, 'dinh.khanh.linh@gmail.com', '0981112211', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (212, 'duong.tuan.kiet@gmail.com', '0981112212', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (213, 'nguyen.thu.ha@gmail.com', '0981112213', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (214, 'trinh.van.bac@gmail.com', '0981112214', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (215, 'mai.phuong.thao@gmail.com', '0981112215', '$2a$10$YU1DmJhrKnqGASqumeht3u5fbzL0GKgnu35Z09rVSA5udQu3geBv.', 2, 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (email) DO UPDATE SET
    phone_number = EXCLUDED.phone_number,
    role_id = EXCLUDED.role_id,
    status_account = EXCLUDED.status_account;

-- 2. HỒ SƠ CÁ NHÂN HỌC VIÊN (USER_PROFILE)
INSERT INTO user_profile (account_id, full_name, gender, bio, updated_at)
VALUES
    (201, 'Nguyễn Văn An', 'MALE', 'Học viên mục tiêu TOEIC 650+ để ra trường', CURRENT_TIMESTAMP),
    (202, 'Trần Thị Bích', 'FEMALE', 'Học viên chuyên cần, ôn thi TOEIC 4 kỹ năng', CURRENT_TIMESTAMP),
    (203, 'Lê Hoàng Nam', 'MALE', 'Cần tăng tốc kỹ năng nghe Part 3-4', CURRENT_TIMESTAMP),
    (204, 'Phạm Minh Đức', 'MALE', 'Mục tiêu cải thiện ngữ pháp ETS Part 5-6', CURRENT_TIMESTAMP),
    (205, 'Hoàng Thu Trang', 'FEMALE', 'Học viên lớp VIP mục tiêu 800+ xin việc', CURRENT_TIMESTAMP),
    (206, 'Vũ Quốc Anh', 'MALE', 'Sinh viên Bách Khoa, mục tiêu bứt phá điểm số', CURRENT_TIMESTAMP),
    (207, 'Đặng Hải Yến', 'FEMALE', 'Học viên lớp K18 Online, tập trung kỹ năng đọc', CURRENT_TIMESTAMP),
    (208, 'Bùi Thanh Tùng', 'MALE', 'Học viên lớp K18, luyện đề thực chiến', CURRENT_TIMESTAMP),
    (209, 'Đỗ Minh Châu', 'FEMALE', 'Học viên chuẩn bị thi chứng chỉ ETS quốc tế', CURRENT_TIMESTAMP),
    (210, 'Ngô Quang Huy', 'MALE', 'Học viên cải thiện khả năng phản xạ nghe', CURRENT_TIMESTAMP),
    (211, 'Đinh Khánh Linh', 'FEMALE', 'Học viên mục tiêu 850+ xin học bổng', CURRENT_TIMESTAMP),
    (212, 'Dương Tuấn Kiệt', 'MALE', 'Học viên lớp K26 cơ sở Cầu Giấy', CURRENT_TIMESTAMP),
    (213, 'Nguyễn Thu Hà', 'FEMALE', 'Học viên lớp K26 cơ sở Cầu Giấy', CURRENT_TIMESTAMP),
    (214, 'Trịnh Văn Bắc', 'MALE', 'Học viên lớp K26 cơ sở Cầu Giấy', CURRENT_TIMESTAMP),
    (215, 'Mai Phương Thảo', 'FEMALE', 'Học viên lớp Master 800+ K10 Chuyên Sâu', CURRENT_TIMESTAMP)
ON CONFLICT (account_id) DO UPDATE SET
    full_name = EXCLUDED.full_name,
    gender = EXCLUDED.gender,
    bio = EXCLUDED.bio;

-- 3. HỒ SƠ HỌC VỤ HỌC VIÊN (STUDENT_PROFILE)
INSERT INTO student_profile (account_id, placement_score, target_score, current_level, updated_at)
VALUES
    (201, 480, 650, 'INTERMEDIATE', CURRENT_TIMESTAMP),
    (202, 520, 650, 'INTERMEDIATE', CURRENT_TIMESTAMP),
    (203, 450, 650, 'BEGINNER_PLUS', CURRENT_TIMESTAMP),
    (204, 490, 650, 'INTERMEDIATE', CURRENT_TIMESTAMP),
    (205, 560, 650, 'UPPER_INTERMEDIATE', CURRENT_TIMESTAMP),
    (206, 510, 650, 'INTERMEDIATE', CURRENT_TIMESTAMP),
    (207, 530, 650, 'INTERMEDIATE', CURRENT_TIMESTAMP),
    (208, 470, 650, 'BEGINNER_PLUS', CURRENT_TIMESTAMP),
    (209, 540, 650, 'INTERMEDIATE', CURRENT_TIMESTAMP),
    (210, 500, 650, 'INTERMEDIATE', CURRENT_TIMESTAMP),
    (211, 620, 800, 'UPPER_INTERMEDIATE', CURRENT_TIMESTAMP),
    (212, 380, 450, 'BEGINNER', CURRENT_TIMESTAMP),
    (213, 390, 450, 'BEGINNER', CURRENT_TIMESTAMP),
    (214, 410, 450, 'BEGINNER', CURRENT_TIMESTAMP),
    (215, 650, 800, 'ADVANCED', CURRENT_TIMESTAMP)
ON CONFLICT (account_id) DO UPDATE SET
    placement_score = EXCLUDED.placement_score,
    target_score = EXCLUDED.target_score,
    current_level = EXCLUDED.current_level;

-- 4. GHI DANH HỌC VIÊN VÀO CÁC LỚP HỌC (COURSE_ENROLLMENT)
-- 4.1 LỚP 3: TOEIC650_K18_ONLINE (Cô Hoàng Yến - Giảng viên ID 102)
INSERT INTO course_enrollment (
    id, enrollment_code, account_id, class_id, student_name, student_phone, student_email,
    original_fee, discount_amount, final_fee, status, hold_expires_at, entry_test_score, target_score,
    attendance_rate, homework_completion_rate, academic_status, risk_warning_level, risk_notes, created_at, updated_at, is_deleted
) VALUES
    (101, 'ENR_CL3_201', 201, 3, 'Nguyễn Văn An', '0981112201', 'nguyen.van.an@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 480, 650, 100.0, 95.0, 'ACTIVE', 'NORMAL', 'Học tập tích cực, phát biểu đều', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (102, 'ENR_CL3_202', 202, 3, 'Trần Thị Bích', '0981112202', 'tran.thi.bich@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 520, 650, 90.0, 85.0, 'ACTIVE', 'NORMAL', 'Làm bài tập đầy đủ', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (103, 'ENR_CL3_203', 203, 3, 'Lê Hoàng Nam', '0981112203', 'le.hoang.nam@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 450, 650, 33.3, 20.0, 'AT_RISK', 'CRITICAL', 'Vắng 3 buổi liên tiếp không phép, nguy cơ trượt mục tiêu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (104, 'ENR_CL3_204', 204, 3, 'Phạm Minh Đức', '0981112204', 'pham.minh.duc@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 490, 650, 66.7, 50.0, 'AT_RISK', 'WARNING_ATTENDANCE', 'Vắng 2 buổi gần đây, cần liên hệ nhắc nhở', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (105, 'ENR_CL3_205', 205, 3, 'Hoàng Thu Trang', '0981112205', 'hoang.thu.trang@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 560, 650, 95.0, 100.0, 'ACTIVE', 'NORMAL', 'Tiến độ rất tốt, hoàn thành 100% bài tập', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (106, 'ENR_CL3_206', 206, 3, 'Vũ Quốc Anh', '0981112206', 'vu.quoc.anh@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 510, 650, 88.0, 80.0, 'ACTIVE', 'NORMAL', 'Đi học đều đặn', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (107, 'ENR_CL3_207', 207, 3, 'Đặng Hải Yến', '0981112207', 'dang.hai.yen@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 530, 650, 92.0, 90.0, 'ACTIVE', 'NORMAL', 'Nắm chắc từ vựng Part 5', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (108, 'ENR_CL3_208', 208, 3, 'Bùi Thanh Tùng', '0981112208', 'bui.thanh.tung@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 470, 650, 80.0, 70.0, 'ACTIVE', 'NORMAL', 'Cần tăng tốc độ đọc Part 7', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (109, 'ENR_CL3_209', 209, 3, 'Đỗ Minh Châu', '0981112209', 'do.minh.chau@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 540, 650, 100.0, 95.0, 'ACTIVE', 'NORMAL', 'Kỹ năng nghe tốt', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (110, 'ENR_CL3_210', 210, 3, 'Ngô Quang Huy', '0981112210', 'ngo.quang.huy@gmail.com', 3500000.00, 0.00, 3500000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 500, 650, 85.0, 75.0, 'ACTIVE', 'NORMAL', 'Cần cải thiện ngữ pháp', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (enrollment_code) DO UPDATE SET 
    student_name = EXCLUDED.student_name,
    student_phone = EXCLUDED.student_phone,
    student_email = EXCLUDED.student_email,
    risk_notes = EXCLUDED.risk_notes;

-- 4.2 LỚP 1: TOEIC450_K25_ONLINE (Thầy Minh Đức - Giảng viên ID 103)
INSERT INTO course_enrollment (
    id, enrollment_code, account_id, class_id, student_name, student_phone, student_email,
    original_fee, discount_amount, final_fee, status, hold_expires_at, entry_test_score, target_score,
    attendance_rate, homework_completion_rate, academic_status, risk_warning_level, risk_notes, created_at, updated_at, is_deleted
) VALUES
    (111, 'ENR_CL1_201', 201, 1, 'Nguyễn Văn An', '0981112201', 'nguyen.van.an@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 350, 450, 100.0, 90.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (112, 'ENR_CL1_202', 202, 1, 'Trần Thị Bích', '0981112202', 'tran.thi.bich@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 380, 450, 100.0, 85.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (113, 'ENR_CL1_203', 203, 1, 'Lê Hoàng Nam', '0981112203', 'le.hoang.nam@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 320, 450, 50.0, 40.0, 'AT_RISK', 'WARNING_ATTENDANCE', 'Vắng 2 buổi liên tiếp', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (114, 'ENR_CL1_204', 204, 1, 'Phạm Minh Đức', '0981112204', 'pham.minh.duc@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 360, 450, 85.0, 80.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (115, 'ENR_CL1_205', 205, 1, 'Hoàng Thu Trang', '0981112205', 'hoang.thu.trang@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 400, 450, 100.0, 100.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (116, 'ENR_CL1_206', 206, 1, 'Vũ Quốc Anh', '0981112206', 'vu.quoc.anh@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 370, 450, 90.0, 80.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (117, 'ENR_CL1_207', 207, 1, 'Đặng Hải Yến', '0981112207', 'dang.hai.yen@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 390, 450, 95.0, 90.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (118, 'ENR_CL1_208', 208, 1, 'Bùi Thanh Tùng', '0981112208', 'bui.thanh.tung@gmail.com', 3200000.00, 0.00, 3200000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 340, 450, 80.0, 70.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (enrollment_code) DO UPDATE SET 
    student_name = EXCLUDED.student_name,
    student_phone = EXCLUDED.student_phone,
    student_email = EXCLUDED.student_email,
    risk_notes = EXCLUDED.risk_notes;

-- 4.3 LỚP 5: TOEIC800_K10_ONLINE (Cô Mai Phương - Giảng viên ID 101)
INSERT INTO course_enrollment (
    id, enrollment_code, account_id, class_id, student_name, student_phone, student_email,
    original_fee, discount_amount, final_fee, status, hold_expires_at, entry_test_score, target_score,
    attendance_rate, homework_completion_rate, academic_status, risk_warning_level, risk_notes, created_at, updated_at, is_deleted
) VALUES
    (119, 'ENR_CL5_201', 201, 5, 'Nguyễn Văn An', '0981112201', 'nguyen.van.an@gmail.com', 4800000.00, 0.00, 4800000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 650, 800, 100.0, 95.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (120, 'ENR_CL5_202', 202, 5, 'Trần Thị Bích', '0981112202', 'tran.thi.bich@gmail.com', 4800000.00, 0.00, 4800000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 680, 800, 95.0, 90.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (121, 'ENR_CL5_205', 205, 5, 'Hoàng Thu Trang', '0981112205', 'hoang.thu.trang@gmail.com', 4800000.00, 0.00, 4800000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 720, 800, 100.0, 100.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (122, 'ENR_CL5_206', 206, 5, 'Vũ Quốc Anh', '0981112206', 'vu.quoc.anh@gmail.com', 4800000.00, 0.00, 4800000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 690, 800, 90.0, 85.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (123, 'ENR_CL5_211', 211, 5, 'Đinh Khánh Linh', '0981112211', 'dinh.khanh.linh@gmail.com', 4800000.00, 0.00, 4800000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 710, 800, 100.0, 100.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (124, 'ENR_CL5_215', 215, 5, 'Mai Phương Thảo', '0981112215', 'mai.phuong.thao@gmail.com', 4800000.00, 0.00, 4800000.00, 'PAID', CURRENT_TIMESTAMP + INTERVAL '30 days', 740, 800, 100.0, 95.0, 'ACTIVE', 'NORMAL', null, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (enrollment_code) DO UPDATE SET 
    student_name = EXCLUDED.student_name,
    student_phone = EXCLUDED.student_phone,
    student_email = EXCLUDED.student_email,
    risk_notes = EXCLUDED.risk_notes;

-- 5. SEED DỮ LIỆU ĐIỂM DANH BAN ĐẦU CHO LỚP 3 (TOEIC650_K18_ONLINE)
-- Đảm bảo check constraint hỗ trợ cả 2 chuẩn tên trạng thái
ALTER TABLE class_attendances DROP CONSTRAINT IF EXISTS chk_attendance_status;
ALTER TABLE class_attendances ADD CONSTRAINT chk_attendance_status 
    CHECK (status IN ('PRESENT', 'ABSENT', 'EXCUSED', 'LATE', 'ABSENT_UNEXCUSED', 'ABSENT_EXCUSED'));

-- Buổi 1:
INSERT INTO class_attendances (class_id, student_id, session_order, attendance_date, status, notes, recorded_by, created_at, updated_at, is_deleted)
VALUES
    (3, 201, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 202, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 203, 1, CURRENT_DATE - INTERVAL '6 days', 'ABSENT_UNEXCUSED', 'Vắng không phép buổi khai giảng', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 204, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 205, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 206, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 207, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 208, 1, CURRENT_DATE - INTERVAL '6 days', 'LATE', 'Vào lớp muộn 10 phút', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 209, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 210, 1, CURRENT_DATE - INTERVAL '6 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (class_id, student_id, session_order) DO UPDATE SET
    status = EXCLUDED.status,
    notes = EXCLUDED.notes;

-- Buổi 2:
INSERT INTO class_attendances (class_id, student_id, session_order, attendance_date, status, notes, recorded_by, created_at, updated_at, is_deleted)
VALUES
    (3, 201, 2, CURRENT_DATE - INTERVAL '4 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 202, 2, CURRENT_DATE - INTERVAL '4 days', 'LATE', 'Sự cố kết nối mạng', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 203, 2, CURRENT_DATE - INTERVAL '4 days', 'ABSENT_UNEXCUSED', 'Vắng buổi thứ 2 liên tiếp', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 204, 2, CURRENT_DATE - INTERVAL '4 days', 'ABSENT_UNEXCUSED', 'Bận việc riêng không báo', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 205, 2, CURRENT_DATE - INTERVAL '4 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 206, 2, CURRENT_DATE - INTERVAL '4 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 207, 2, CURRENT_DATE - INTERVAL '4 days', 'ABSENT_EXCUSED', 'Xin phép giáo viên đi khám sức khỏe', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 208, 2, CURRENT_DATE - INTERVAL '4 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 209, 2, CURRENT_DATE - INTERVAL '4 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 210, 2, CURRENT_DATE - INTERVAL '4 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (class_id, student_id, session_order) DO UPDATE SET
    status = EXCLUDED.status,
    notes = EXCLUDED.notes;

-- Buổi 3:
INSERT INTO class_attendances (class_id, student_id, session_order, attendance_date, status, notes, recorded_by, created_at, updated_at, is_deleted)
VALUES
    (3, 201, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 202, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 203, 3, CURRENT_DATE - INTERVAL '1 days', 'ABSENT_UNEXCUSED', 'Vắng 3 buổi liên tiếp', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 204, 3, CURRENT_DATE - INTERVAL '1 days', 'ABSENT_UNEXCUSED', 'Vắng buổi thứ 2 liên tiếp', 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 205, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 206, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 207, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 208, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 209, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false),
    (3, 210, 3, CURRENT_DATE - INTERVAL '1 days', 'PRESENT', null, 102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, false)
ON CONFLICT (class_id, student_id, session_order) DO UPDATE SET
    status = EXCLUDED.status,
    notes = EXCLUDED.notes;

-- 6. CẬP NHẬT SỐ LƯỢNG HỌC VIÊN HIỆN TẠI (CURRENT_STUDENTS) TRONG COURSE_CLASS
UPDATE course_class c
SET current_students = (
    SELECT COUNT(*) 
    FROM course_enrollment e 
    WHERE e.class_id = c.id AND e.status = 'PAID' AND e.is_deleted = false
);

-- 7. ĐỒNG BỘ SEQUENCES ĐỂ TRÁNH XUNG ĐỘT
SELECT setval('account_id_seq', (SELECT MAX(id) FROM account));
SELECT setval('course_enrollment_id_seq', (SELECT MAX(id) FROM course_enrollment));
SELECT setval('class_attendances_id_seq', (SELECT COALESCE(MAX(id), 1) FROM class_attendances));
