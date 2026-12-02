CREATE TABLE rag_conversation (
    id uuid PRIMARY KEY,
    account_id bigint NOT NULL REFERENCES account(id) ON DELETE CASCADE,
    version bigint NOT NULL DEFAULT 0,
    updated_at timestamptz NOT NULL DEFAULT now(),
    expires_at timestamptz NOT NULL DEFAULT now() + interval '30 days'
);
CREATE INDEX rag_conversation_expiry_idx ON rag_conversation(expires_at);
CREATE TABLE rag_turn (
    conversation_id uuid NOT NULL REFERENCES rag_conversation(id) ON DELETE CASCADE,
    position bigint NOT NULL,
    question text NOT NULL,
    answer text NOT NULL,
    citations jsonb NOT NULL,
    PRIMARY KEY (conversation_id, position)
);
