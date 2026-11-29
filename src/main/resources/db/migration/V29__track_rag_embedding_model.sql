ALTER TABLE rag_document
    ADD COLUMN embedding_model text,
    ADD COLUMN embedding_dimension integer;

ALTER TABLE rag_document
    ADD CONSTRAINT rag_document_embedding_contract_check CHECK (
        (embedding_model IS NULL AND embedding_dimension IS NULL)
        OR (embedding_model IS NOT NULL AND embedding_model <> ''
            AND embedding_dimension IS NOT NULL AND embedding_dimension = 1024)
    );

CREATE INDEX rag_document_embedding_model_idx
    ON rag_document (embedding_model, embedding_dimension);
