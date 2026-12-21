# RAG Core

The backend keeps RAG endpoints disabled unless `RAG_ENABLED=true`. Flyway migration
V26 runs independently of that flag. The PostgreSQL server must have pgvector
installed and the migration account must be able to enable its extension, or an
administrator must enable it first.

Set `COHERE_API_KEY`, `MUSE_API_KEY`, and `MUSE_API_BASE_URL` in the backend process
environment. Use the Muse OpenAI-compatible API root, typically ending in `/v1`,
without the `/chat/completions` suffix. Set `MUSE_API_MODEL` to configure the
single model used for answer generation, query rewriting, clarification and
document ingestion; it defaults to `muse-spark-1.3`. `MUSE_API_TIMEOUT_SECONDS`
sets the shared timeout. `RAG_MIN_SIMILARITY` is also optional. Changing the Cohere embedding
model requires rebuilding the corpus before serving new queries.

- As an admin, upload an approved public TOEIC PDF, DOCX, Markdown or UTF-8 TXT to
  `POST /api/v1/admin/rag/documents` using multipart field `file`.
- As an authenticated user, send `{"question":"What does invoice mean?"}` to
  `POST /api/v1/rag/query`. The response includes the answer and retrieved sources.
- For staging acceptance, verify the Muse model ID, Cohere's 1024-dimensional
  embeddings, the RAG migrations and retrieval against at least 30 labeled
  Vietnamese/English questions before enabling production.

Ingestion now applies the same sentence-aware chunker to PDF, Markdown, TXT and
DOCX. Chunks are limited to 1,800 characters with up to 180 characters of
overlap. V29 records the embedding model and dimension on newly indexed
documents. Existing documents migrated by V29 have unknown embedding metadata
and remain searchable for continuity; verify their original model before
changing `COHERE_EMBEDDING_MODEL`, then re-upload/re-index them to tag the corpus.
An upload with the same content hash is skipped only when its stored embedding
contract matches the active model and dimension.

Every answer path uses grounded generation: source IDs and exact quotes are
validated, claims are checked against their quotes, and the context is bounded
to at most 8 chunks / 8,000 characters. If validation fails, the API returns a
Vietnamese insufficient-evidence response. The generation feature flag below
controls persistent conversation history, not grounding.

## Advanced retrieval

Enable with `RAG_ADVANCED_RETRIEVAL_ENABLED=true`. The query request can include
`"filters":{"category":"GRAMMAR"}`. Categories match ingestion labels exactly.
Explicit filters apply even when advanced retrieval is disabled. V27 indexes
existing chunks without re-embedding. Cohere rerank defaults to
`rerank-v5.0-fast`. At most 20 fused candidates are sent to Cohere; the top 5
are returned to generation. Set `rag.retrieval.min-rerank-score` only after
calibration. The advanced retrieval flag remains off by default until the
staging quality gate passes.

Run the PostgreSQL regression against a test database with pgvector using
`RAG_TEST_JDBC_URL`, `RAG_TEST_DB_USER`, and `RAG_TEST_DB_PASSWORD`.
The test uses a temporary schema inside a rolled-back transaction. Run
`mvnw -Dtest=HybridSearchDatabaseTest test`.

## Advanced generation

Enable with `RAG_ADVANCED_GENERATION_ENABLED=true` to persist conversation
history. Include the returned
`conversationId` in subsequent query requests. Only the owning account can
continue or delete a conversation. Delete with
`DELETE /api/v1/rag/conversations/{id}`. Conversations expire after 30 days
without a saved turn. An HTTP 409 means the client can retry against the
updated history.

The backend verifies source IDs and exact excerpts before asking Muse to
verify each claim. Citation [n] points to the nth entry in `sources`.

## Staging quality gate

Do not enable advanced retrieval in production until the corpus owner labels at
least 30 representative Vietnamese/English questions with relevant source IDs.
Use [`rag-evaluation-template.csv`](rag-evaluation-template.csv) to record cases.
Include paraphrases, exact TOEIC vocabulary, answer choices, category filters,
and questions that are not answerable from the corpus. Compare vector-only and
hybrid retrieval on the same set. Require zero filter leaks, Recall@5 and MRR@5
no worse than baseline, plus a measured gain on at least one. Record p95 latency,
provider failures/fallbacks and cost. The repo contains the benchmark plan, but
the labeled corpus-specific set and run results still need to be produced in
staging.
