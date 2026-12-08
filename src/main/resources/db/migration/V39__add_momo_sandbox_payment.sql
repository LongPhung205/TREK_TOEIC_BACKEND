INSERT INTO payment_method (method_code, method_name, icon_url, is_active)
VALUES ('MOMO_SANDBOX', 'MoMo Sandbox', '/assets/icons/momo.svg', TRUE)
ON CONFLICT (method_code) DO UPDATE SET method_name = EXCLUDED.method_name;

ALTER TABLE payment_transaction
    ADD COLUMN IF NOT EXISTS gateway_request_id VARCHAR(100);

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_transaction_gateway_request_id
    ON payment_transaction(gateway_request_id)
    WHERE gateway_request_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_payment_transaction_method_status
    ON payment_transaction(method_id, status);
