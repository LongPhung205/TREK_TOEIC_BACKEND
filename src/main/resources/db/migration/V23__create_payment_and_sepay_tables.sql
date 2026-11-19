-- ===================================================================
-- V23: Tạo bảng quản lý thanh toán học phí qua SePay Sandbox
-- Bao gồm: payment_method, payment_transaction, payment_webhook_log, payment_receipt
-- ===================================================================

-- 1. BẢNG PHƯƠNG THỨC THANH TOÁN
CREATE TABLE IF NOT EXISTS payment_method (
    id SERIAL PRIMARY KEY,
    method_code VARCHAR(30) NOT NULL UNIQUE,
    method_name VARCHAR(100) NOT NULL,
    icon_url VARCHAR(255) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO payment_method (method_code, method_name, icon_url, is_active) VALUES
    ('SEPAY_SANDBOX', 'Cổng thanh toán SePay Sandbox (Chuyển khoản & Thẻ)', '/assets/icons/sepay.svg', true),
    ('CASH', 'Thanh toán tiền mặt tại quầy', '/assets/icons/cash.svg', true)
ON CONFLICT (method_code) DO NOTHING;

-- 2. BẢNG GIAO DỊCH THANH TOÁN
CREATE TABLE IF NOT EXISTS payment_transaction (
    id BIGSERIAL PRIMARY KEY,
    transaction_code VARCHAR(50) NOT NULL UNIQUE,
    enrollment_id BIGINT NOT NULL REFERENCES course_enrollment(id),
    account_id BIGINT NOT NULL REFERENCES account(id),
    method_id INT NOT NULL REFERENCES payment_method(id),
    amount DECIMAL(15, 2) NOT NULL,
    reference_code VARCHAR(50) NOT NULL,
    gateway_transaction_id VARCHAR(100) NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    checkout_url TEXT NULL,
    expires_at TIMESTAMP NOT NULL,
    paid_at TIMESTAMP NULL,
    note TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_pay_txn_code ON payment_transaction(transaction_code);
CREATE INDEX IF NOT EXISTS idx_pay_txn_enrollment ON payment_transaction(enrollment_id);
CREATE INDEX IF NOT EXISTS idx_pay_txn_account ON payment_transaction(account_id);
CREATE INDEX IF NOT EXISTS idx_pay_txn_status ON payment_transaction(status);
CREATE INDEX IF NOT EXISTS idx_pay_txn_ref_code ON payment_transaction(reference_code);

-- 3. BẢNG NHẬT KÝ WEBHOOK & IDEMPOTENCY
CREATE TABLE IF NOT EXISTS payment_webhook_log (
    id BIGSERIAL PRIMARY KEY,
    gateway_name VARCHAR(50) NOT NULL DEFAULT 'SEPAY_SANDBOX',
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    payload_json TEXT NOT NULL,
    processed_status VARCHAR(30) NOT NULL DEFAULT 'PROCESSED',
    error_message TEXT NULL,
    received_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_pay_webhook_idempotency ON payment_webhook_log(idempotency_key);

-- 4. BẢNG BIÊN LAI THU HỌC PHÍ ĐIỆN TỬ
CREATE TABLE IF NOT EXISTS payment_receipt (
    id BIGSERIAL PRIMARY KEY,
    receipt_code VARCHAR(50) NOT NULL UNIQUE,
    transaction_id BIGINT NOT NULL UNIQUE REFERENCES payment_transaction(id),
    student_name VARCHAR(100) NOT NULL,
    course_name VARCHAR(200) NOT NULL,
    class_name VARCHAR(150) NOT NULL,
    amount_paid DECIMAL(15, 2) NOT NULL,
    pdf_url VARCHAR(255) NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_pay_receipt_code ON payment_receipt(receipt_code);
