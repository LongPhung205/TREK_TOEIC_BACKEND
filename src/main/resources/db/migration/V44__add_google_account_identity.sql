ALTER TABLE account
    ALTER COLUMN phone_number DROP NOT NULL,
    ALTER COLUMN password_hash DROP NOT NULL;

CREATE TABLE account_identity (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    provider VARCHAR(30) NOT NULL,
    provider_subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_account_identity_provider_subject UNIQUE (provider, provider_subject),
    CONSTRAINT uk_account_identity_account_provider UNIQUE (account_id, provider)
);
