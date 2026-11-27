# Phase 2 — Advanced Retrieval

**Goal:** Improve retrieval for Vietnamese and English TOEIC questions while preserving Phase 1 authentication, answer and source formats, and the existing corpus.

**Implementation status:** Core hybrid retrieval, per-document embedding-model
metadata, bounded overlapping chunks, and grounded generation are implemented.
The quality benchmark and staging rollout remain acceptance gates; unit and
database checks do not establish answer quality.

## 0. Protect the embedding contract

- Keep Cohere Embed API calls direct so `output_dimension=1024` remains explicit;
  the installed LangChain4j Cohere embedding adapter does not expose that field.
- Keep pgvector at 1024 dimensions. V29 records model and dimension for newly
  indexed documents. Existing migrated rows have unknown model metadata and
  remain queryable until an operator verifies/reindexes them.
- On duplicate upload, skip provider calls only when the stored model/dimension
  match. Otherwise re-embed and replace that document's chunks transactionally.
- Before changing the embedding model, reindex legacy rows or verify their
  original model; model-mismatched tagged documents are excluded from retrieval.

## 0.5. Normalize chunking and context limits

- Apply sentence-aware 1,800-character chunks with up to 180-character overlap
  to PDF, TXT, Markdown and DOCX. Keep DOCX question/section structure before
  applying the shared chunker.
- Bound every generation context to at most eight chunks and 8,000 characters.

## 1. Classify and rewrite with Muse Contributor

- Add QueryClassifier and keep QueryRewriter. Run both responsibilities in one Contributor request. Parse a typed result with intent (TOEIC_EXPLANATION, COMPLEX_QUESTION, OTHER), category hint from the existing ingestion enum, and retrievalQuery.
- Validate the result. Preserve quoted text, English exam sentences and answer choices. Fall back to the original question and OTHER intent on timeout or invalid output. Keep the original question for keyword search, reranking, and Muse Standard.

## 2. Filter metadata and search both indexes

- Extend POST /api/v1/rag/query with optional filters containing category. Validate against the existing category enum and return 400 for invalid values. Keep the original question-only request valid. Apply explicit filters in SQL before ranking and limiting both branches. Do not relax explicit filters. A Contributor category hint is telemetry only initially because ingestion may misclassify a source.
- Add the next Flyway migration after checking the latest version. Add a stored tsvector generated from rag_chunk.content with the simple dictionary and a GIN index. Add a category index on rag_document. Existing rows gain lexical indexing without re-embedding or changing chunk IDs.
- Add HybridRetriever. Run cosine retrieval over pgvector using the rewritten query, existing minimum similarity and top 20. Run PostgreSQL full-text retrieval using the original question, websearch_to_tsquery with the simple dictionary, ts_rank_cd, and top 20. Use chunk ID as a stable tie-breaker. If the rewritten vector branch returns no results, retry it once with the original.

## 3. Fuse and rerank

- Fuse the two ranked lists by chunk ID using RRF with k=60 and one-based ranks. Sum 1/(60+rank) for each branch in which the chunk appears. Sort descending and tie-break by chunk ID. Pass at most 20 unique chunks to Cohere.
- Implement RerankingService with LangChain4j CohereScoringModel on the Cohere v2 endpoint, defaulting to rerank-v5.0-fast. Send at most 20 ordered chunk texts for the original question and keep the top 5 scored results. Validate score count and finite [0,1] values. The current adapter returns scores for all submitted documents, so top-5 selection happens locally.
- Keep relevance scores separate from cosine and RRF scores. Make the Cohere threshold configurable, initially disabled until measured on staging. On Cohere timeout, 429, 5xx or malformed response, fall back to top 5 RRF and record degradation. A successful rerank with zero hits above an enabled threshold returns no sources. No candidates means no Cohere rerank or Muse Standard call.

## 4. Verification and rollout

- Test Contributor schema and fallbacks, quoted text and A–D preservation, RRF duplicates/ties/empty branches, Cohere index mapping and degradation. Integration test on real PostgreSQL + pgvector for migration over Phase 1 data, filtered ranks before LIMIT, lexical-only and vector-only hits, and source ID preservation. Verify old API clients and explicit empty filters.
- Add rag.retrieval.advanced-enabled with default false. Run old and new retrieval against the same labeled set of at least 30 VI/EN questions, including exact terms, paraphrases, choices, out-of-scope questions and category filters. Require zero filter leaks, Recall@5 and MRR@5 at least equal to Phase 1, and a gain on at least one. Review retrieval p95 and provider costs before enabling production.
- Track candidate counts by branch, Contributor and rerank fallbacks, no-source rate, and per-stage latency without logging question text or credentials. Roll back by disabling advanced retrieval. When a request includes an explicit filter, enforce it even in Phase 1 fallback mode.

**Scope:** Backend retrieval only. Reuse PostgreSQL, existing embeddings and Muse Standard answer generation. No HNSW, external search engine, personal memory, or frontend changes in this phase.
