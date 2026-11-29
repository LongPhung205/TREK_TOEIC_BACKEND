CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE rag_document (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sha256 char(64) NOT NULL UNIQUE,
    source_name text NOT NULL,
    category varchar(32) NOT NULL
);

CREATE TABLE rag_chunk (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_id bigint NOT NULL REFERENCES rag_document(id) ON DELETE CASCADE,
    position integer NOT NULL,
    page integer,
    content text NOT NULL,
    embedding vector(1024) NOT NULL,
    UNIQUE (document_id, position)
);
