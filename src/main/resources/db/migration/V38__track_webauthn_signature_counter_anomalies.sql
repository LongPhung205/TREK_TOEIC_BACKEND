ALTER TABLE webauthn_credentials
    ADD COLUMN IF NOT EXISTS signature_counter_anomaly BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS counter_expected_minimum BIGINT NULL,
    ADD COLUMN IF NOT EXISTS counter_received BIGINT NULL,
    ADD COLUMN IF NOT EXISTS counter_anomaly_detected_at TIMESTAMP NULL;

COMMENT ON COLUMN webauthn_credentials.signature_counter_anomaly IS
    'True when WebAuthn rejected a signed assertion because its counter did not increase';
