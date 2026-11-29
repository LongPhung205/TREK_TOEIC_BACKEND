-- ===================================================================
-- V25: Bổ sung thông tin đối soát giao dịch ngân hàng & tiền mặt
-- ===================================================================

ALTER TABLE payment_transaction
    ADD COLUMN IF NOT EXISTS reconciliation_type VARCHAR(30) NOT NULL DEFAULT 'NONE',
    ADD COLUMN IF NOT EXISTS reconciled_by BIGINT REFERENCES account(id),
    ADD COLUMN IF NOT EXISTS reconciled_at TIMESTAMP;

-- Cập nhật dữ liệu lịch sử: Các giao dịch thành công trước đây được coi là tự động đối soát qua SePay
UPDATE payment_transaction
SET reconciliation_type = 'AUTO', reconciled_at = paid_at
WHERE status = 'SUCCESS' AND reconciliation_type = 'NONE';

CREATE INDEX IF NOT EXISTS idx_pay_txn_reconcile ON payment_transaction(reconciliation_type);
