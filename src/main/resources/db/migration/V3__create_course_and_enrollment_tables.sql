-- ===================================================================
-- V3__create_course_and_enrollment_tables.sql
-- Khởi tạo các bảng phục vụ phân hệ Đăng ký Khóa học (FC_dangkikhoahoc)
-- Hệ cơ sở dữ liệu: PostgreSQL 16
-- ===================================================================

-- 1. BẢNG COURSE_CATEGORY (Danh mục phân loại nhóm khóa học TOEIC)
CREATE TABLE IF NOT EXISTS course_category (
    id BIGSERIAL PRIMARY KEY,
    category_code VARCHAR(50) NOT NULL UNIQUE,
    category_name VARCHAR(100) NOT NULL,
    description TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_course_category_code ON course_category(category_code);

-- 2. BẢNG COURSE (Danh mục chi tiết khóa học)
CREATE TABLE IF NOT EXISTS course (
    id BIGSERIAL PRIMARY KEY,
    category_id BIGINT NOT NULL REFERENCES course_category(id),
    course_code VARCHAR(50) NOT NULL UNIQUE,
    course_name VARCHAR(200) NOT NULL,
    target_score INT NOT NULL,
    duration_weeks INT NOT NULL,
    total_sessions INT NOT NULL,
    original_fee DECIMAL(15, 2) NOT NULL,
    discounted_fee DECIMAL(15, 2) NULL,
    banner_url VARCHAR(255) NULL,
    syllabus TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_course_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX IF NOT EXISTS idx_course_code ON course(course_code);
CREATE INDEX IF NOT EXISTS idx_course_category_id ON course(category_id);
CREATE INDEX IF NOT EXISTS idx_course_status ON course(status);
CREATE INDEX IF NOT EXISTS idx_course_target_score ON course(target_score);

-- 3. BẢNG COURSE_CLASS (Lớp học sắp mở thuộc khóa học)
CREATE TABLE IF NOT EXISTS course_class (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL REFERENCES course(id),
    teacher_id BIGINT NULL REFERENCES account(id),
    class_code VARCHAR(50) NOT NULL UNIQUE,
    class_name VARCHAR(150) NOT NULL,
    learning_format VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    schedule_text VARCHAR(100) NOT NULL,
    room_or_link VARCHAR(255) NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    max_students INT NOT NULL DEFAULT 25,
    current_students INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_class_format CHECK (learning_format IN ('ONLINE', 'OFFLINE')),
    CONSTRAINT chk_class_status CHECK (status IN ('OPEN', 'FULL', 'IN_PROGRESS', 'CLOSED'))
);

CREATE INDEX IF NOT EXISTS idx_course_class_course_id ON course_class(course_id);
CREATE INDEX IF NOT EXISTS idx_course_class_code ON course_class(class_code);
CREATE INDEX IF NOT EXISTS idx_course_class_status ON course_class(status);
CREATE INDEX IF NOT EXISTS idx_course_class_format ON course_class(learning_format);

-- 4. BẢNG PROMOTION_VOUCHER (Mã giảm giá ưu đãi học phí)
CREATE TABLE IF NOT EXISTS promotion_voucher (
    id BIGSERIAL PRIMARY KEY,
    voucher_code VARCHAR(30) NOT NULL UNIQUE,
    voucher_name VARCHAR(150) NOT NULL,
    discount_type VARCHAR(20) NOT NULL DEFAULT 'PERCENT',
    discount_value DECIMAL(15, 2) NOT NULL,
    max_discount_amount DECIMAL(15, 2) NULL,
    min_order_value DECIMAL(15, 2) NULL,
    start_date TIMESTAMP NOT NULL,
    end_date TIMESTAMP NOT NULL,
    usage_limit INT NOT NULL DEFAULT 100,
    used_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_voucher_discount_type CHECK (discount_type IN ('PERCENT', 'FIXED_AMOUNT')),
    CONSTRAINT chk_voucher_status CHECK (status IN ('ACTIVE', 'EXPIRED', 'DISABLED'))
);

CREATE INDEX IF NOT EXISTS idx_voucher_code ON promotion_voucher(voucher_code);
CREATE INDEX IF NOT EXISTS idx_voucher_status ON promotion_voucher(status);

-- 5. BẢNG COURSE_ENROLLMENT (Đơn đăng ký ghi danh giữ chỗ)
CREATE TABLE IF NOT EXISTS course_enrollment (
    id BIGSERIAL PRIMARY KEY,
    enrollment_code VARCHAR(50) NOT NULL UNIQUE,
    account_id BIGINT NULL REFERENCES account(id),
    class_id BIGINT NOT NULL REFERENCES course_class(id),
    voucher_id BIGINT NULL REFERENCES promotion_voucher(id),
    student_name VARCHAR(100) NOT NULL,
    student_phone VARCHAR(10) NOT NULL,
    student_email VARCHAR(150) NOT NULL,
    original_fee DECIMAL(15, 2) NOT NULL,
    discount_amount DECIMAL(15, 2) NOT NULL DEFAULT 0.00,
    final_fee DECIMAL(15, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING_PAYMENT',
    hold_expires_at TIMESTAMP NOT NULL,
    note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_enrollment_status CHECK (status IN ('PENDING_PAYMENT', 'PAID', 'CANCELLED', 'EXPIRED'))
);

CREATE INDEX IF NOT EXISTS idx_enrollment_code ON course_enrollment(enrollment_code);
CREATE INDEX IF NOT EXISTS idx_enrollment_account_id ON course_enrollment(account_id);
CREATE INDEX IF NOT EXISTS idx_enrollment_class_id ON course_enrollment(class_id);
CREATE INDEX IF NOT EXISTS idx_enrollment_status ON course_enrollment(status);
CREATE INDEX IF NOT EXISTS idx_enrollment_hold_expires ON course_enrollment(hold_expires_at);
CREATE INDEX IF NOT EXISTS idx_enrollment_phone_email ON course_enrollment(student_phone, student_email);

-- ===================================================================
-- SEED DATA MẪU KHÓA HỌC, LỚP HỌC & VOUCHER
-- ===================================================================

-- 1. Seed Course Categories
INSERT INTO course_category (id, category_code, category_name, description) VALUES
    (1, 'TOEIC_FOUNDATION', 'TOEIC Nền tảng (Mục tiêu 450 - 550+)', 'Khóa học củng cố lại toàn bộ ngữ pháp căn bản, phát âm và từ vựng thông dụng cho người mất gốc.'),
    (2, 'TOEIC_TARGET_650', 'TOEIC Bứt phá (Mục tiêu 650 - 750+)', 'Khóa học chuyên sâu chiến thuật xử lý 7 Part TOEIC, luyện kỹ năng nghe đoạn hội thoại và đọc hiểu nhanh.'),
    (3, 'TOEIC_INTENSIVE_800', 'TOEIC Cao cấp Master (Mục tiêu 800 - 990)', 'Khóa học làm chủ các bẫy đề thi nâng cao, tăng tốc độ đọc Part 7 và nghe Part 3-4 đạt điểm tối đa.')
ON CONFLICT (category_code) DO NOTHING;

-- 2. Seed Courses
INSERT INTO course (id, category_id, course_code, course_name, target_score, duration_weeks, total_sessions, original_fee, discounted_fee, banner_url, syllabus, status) VALUES
    (1, 1, 'TOEIC_450_FOUNDATION', 'Khóa học Luyện thi TOEIC Nền Tảng 450+', 450, 10, 30, 3500000.00, 3200000.00, '/assets/images/courses/toeic-450.jpg', 
    '{"stages":[{"week":"Tuần 1-3","title":"Ngữ pháp cốt lõi & Phát âm chuẩn","content":"Tổng hợp 12 thì cơ bản, từ loại, mệnh đề quan hệ và ngữ âm Part 1-2"},{"week":"Tuần 4-7","title":"Luyện nghe phản xạ Part 1 & 2","content":"Phương pháp nghe bắt từ khóa, bẫy đồng âm, chiến lược loại trừ đáp án nhiễu"},{"week":"Tuần 8-10","title":"Làm quen Part 5 & Mini Test","content":"Mẹo làm nhanh 30 câu Part 5 trong 15 phút, thi thử đánh giá tiến độ"}]}', 'ACTIVE'),

    (2, 2, 'TOEIC_650_BREAKTHROUGH', 'Khóa học TOEIC Chinh Phục 650+ Cam Kết Đầu Ra', 650, 12, 36, 5500000.00, 4800000.00, '/assets/images/courses/toeic-650.jpg',
    '{"stages":[{"week":"Tuần 1-4","title":"Chiến thuật Listening Part 3 & 4","content":"Kỹ thuật đọc trước câu hỏi, phân tích tranh biểu đồ, nghe hội thoại 3 người"},{"week":"Tuần 5-8","title":"Tối ưu hóa Reading Part 6 & 7","content":"Kỹ năng Skimming & Scanning đoạn văn đơn, email, thông báo tuyển dụng"},{"week":"Tuần 9-12","title":"Luyện đề Full Test & Tổng ôn chiến thuật","content":"Bấm giờ làm bài thi thử 200 câu format ETS, chữa chi tiết và bù lỗ hổng kiến thức"}]}', 'ACTIVE'),

    (3, 3, 'TOEIC_800_MASTER', 'Khóa học TOEIC Master 800+ Chuyên Sâu Cấp Tốc', 800, 10, 30, 6800000.00, 5900000.00, '/assets/images/courses/toeic-800.jpg',
    '{"stages":[{"week":"Tuần 1-3","title":"Nâng cao từ vựng chuyên ngành & Paraphrase","content":"Từ vựng tài chính, thương mại, hợp đồng; bẫy ngữ âm nối âm, nuốt âm"},{"week":"Tuần 4-7","title":"Xử lý văn bản kép & văn bản ba Part 7","content":"Phương pháp cross-reference giữa các văn bản, làm chủ bài đọc dài khó"},{"week":"Tuần 8-10","title":"Bộ đề thi thật sát nhất ETS Format","content":"Luyện áp lực phòng thi 120 phút, bí quyết đạt điểm Listening 450+ và Reading 400+"}]}', 'ACTIVE'),

    (4, 2, 'TOEIC_PRACTICE_FAST', 'Khóa Luyện Giải Đề Cấp Tốc 30 Ngày', 600, 6, 18, 2800000.00, 2500000.00, '/assets/images/courses/toeic-practice.jpg',
    '{"stages":[{"week":"Tuần 1-3","title":"Giải đề Part 1 - 4 Listening","content":"Tổng hợp 1000 câu nghe chọn lọc có tỉ lệ trúng đề cao nhất"},{"week":"Tuần 4-6","title":"Giải đề Part 5 - 7 Reading","content":"Mẹo xử lý bài đọc dài không cần dịch toàn bộ, chiến thuật canh giờ chuẩn xác"}]}', 'ACTIVE')
ON CONFLICT (course_code) DO NOTHING;

-- 3. Seed Course Classes
INSERT INTO course_class (id, course_id, class_code, class_name, learning_format, schedule_text, room_or_link, start_date, end_date, max_students, current_students, status) VALUES
    (1, 1, 'TOEIC450_K25_ONLINE', 'Lớp TOEIC 450+ K25 Online Live', 'ONLINE', 'Thứ 2, 4, 6 (18:00 - 19:30)', 'https://meet.trektoeic.com/room/toeic450-k25', CURRENT_DATE + INTERVAL '7 days', CURRENT_DATE + INTERVAL '77 days', 30, 12, 'OPEN'),
    (2, 1, 'TOEIC450_K26_OFFLINE', 'Lớp TOEIC 450+ K26 Cơ sở Cầu Giấy', 'OFFLINE', 'Thứ 3, 5, 7 (19:30 - 21:00)', 'Phòng Lab 302, Cơ sở 1 Cầu Giấy', CURRENT_DATE + INTERVAL '10 days', CURRENT_DATE + INTERVAL '80 days', 25, 23, 'OPEN'),
    (3, 2, 'TOEIC650_K18_ONLINE', 'Lớp TOEIC 650+ K18 Online VIP', 'ONLINE', 'Thứ 2, 4, 6 (19:45 - 21:15)', 'https://meet.trektoeic.com/room/toeic650-k18', CURRENT_DATE + INTERVAL '5 days', CURRENT_DATE + INTERVAL '89 days', 35, 34, 'OPEN'),
    (4, 2, 'TOEIC650_K19_OFFLINE', 'Lớp TOEIC 650+ K19 Cơ sở Bách Khoa', 'OFFLINE', 'Thứ 3, 5, 7 (18:00 - 19:30)', 'Phòng A1-205, Cơ sở 2 Bách Khoa', CURRENT_DATE + INTERVAL '12 days', CURRENT_DATE + INTERVAL '96 days', 25, 25, 'FULL'),
    (5, 3, 'TOEIC800_K10_ONLINE', 'Lớp Master 800+ K10 Chuyên Sâu', 'ONLINE', 'Thứ 7, Chủ Nhật (09:00 - 11:30)', 'https://meet.trektoeic.com/room/toeic800-k10', CURRENT_DATE + INTERVAL '8 days', CURRENT_DATE + INTERVAL '78 days', 25, 8, 'OPEN'),
    (6, 4, 'TOEICFAST_K05_ONLINE', 'Lớp Cấp Tốc K05 Online Buổi Tối', 'ONLINE', 'Thứ 2, 4, 6 (20:00 - 21:30)', 'https://meet.trektoeic.com/room/fast-k05', CURRENT_DATE + INTERVAL '4 days', CURRENT_DATE + INTERVAL '46 days', 30, 5, 'OPEN')
ON CONFLICT (class_code) DO NOTHING;

-- 4. Seed Promotion Vouchers
INSERT INTO promotion_voucher (id, voucher_code, voucher_name, discount_type, discount_value, max_discount_amount, min_order_value, start_date, end_date, usage_limit, used_count, status) VALUES
    (1, 'CHAOBANMOI', 'Ưu đãi chào tân học viên TREK_TOEIC', 'PERCENT', 10.00, 500000.00, 3000000.00, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP + INTERVAL '180 days', 200, 15, 'ACTIVE'),
    (2, 'SALE500K', 'Giảm trực tiếp 500.000 VNĐ mừng khai giảng', 'FIXED_AMOUNT', 500000.00, NULL, 4000000.00, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP + INTERVAL '90 days', 100, 8, 'ACTIVE'),
    (3, 'TOEICVIP', 'Tri ân học viên VIP TOEIC 800+', 'PERCENT', 15.00, 1000000.00, 5000000.00, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP + INTERVAL '60 days', 50, 2, 'ACTIVE')
ON CONFLICT (voucher_code) DO NOTHING;

-- Đồng bộ sequence cho các bảng
SELECT setval('course_category_id_seq', (SELECT COALESCE(MAX(id), 1) FROM course_category));
SELECT setval('course_id_seq', (SELECT COALESCE(MAX(id), 1) FROM course));
SELECT setval('course_class_id_seq', (SELECT COALESCE(MAX(id), 1) FROM course_class));
SELECT setval('promotion_voucher_id_seq', (SELECT COALESCE(MAX(id), 1) FROM promotion_voucher));

