ALTER TABLE rag_chunk ADD COLUMN search_terms tsvector
    GENERATED ALWAYS AS (to_tsvector('simple', content)) STORED;
CREATE INDEX rag_chunk_search_terms_idx ON rag_chunk USING gin (search_terms);
CREATE INDEX rag_document_category_idx ON rag_document (category);
