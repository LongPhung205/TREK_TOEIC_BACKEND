package com.phungvanlong.trektoeic.ai.infrastructure.vectorstore;

import com.phungvanlong.trektoeic.ai.ingestion.DocumentParser;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;

import java.util.Arrays;
import java.util.List;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class PgVectorStore implements VectorStore {

    private final JdbcTemplate jdbc;

    public PgVectorStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Long find(String sha) {
        return jdbc.query("SELECT id FROM rag_document WHERE sha256 = ?", (rs, n) -> rs.getLong(1), sha)
                .stream().findFirst().orElse(null);
    }

    public EmbeddingContract embeddingContract(long documentId) {
        return jdbc.query("SELECT embedding_model, embedding_dimension FROM rag_document WHERE id = ?",
                (rs, n) -> new EmbeddingContract(rs.getString(1),
                        (Integer) rs.getObject(2)), documentId).stream().findFirst().orElse(null);
    }

    public List<DocumentSummary> documents(int page, int size) {
        return jdbc.query("""
                SELECT d.id, d.source_name, d.category, count(c.id) AS chunk_count
                FROM rag_document d LEFT JOIN rag_chunk c ON c.document_id = d.id
                GROUP BY d.id ORDER BY d.id DESC LIMIT ? OFFSET ?
                """, (rs, n) -> new DocumentSummary(rs.getLong("id"), rs.getString("source_name"),
                rs.getString("category"), rs.getLong("chunk_count")), size, (long) page * size);
    }

    public long documentCount() {
        return jdbc.queryForObject("SELECT count(*) FROM rag_document", Long.class);
    }

    public DocumentSummary document(long id) {
        return jdbc.query("""
                SELECT d.id, d.source_name, d.category, count(c.id) AS chunk_count
                FROM rag_document d LEFT JOIN rag_chunk c ON c.document_id = d.id
                WHERE d.id = ? GROUP BY d.id
                """, (rs, n) -> new DocumentSummary(rs.getLong("id"), rs.getString("source_name"),
                rs.getString("category"), rs.getLong("chunk_count")), id).stream().findFirst().orElse(null);
    }

    public boolean updateDocument(long id, String name, String category) {
        return jdbc.update("UPDATE rag_document SET source_name = ?, category = ? WHERE id = ?",
                name, category, id) == 1;
    }

    public boolean deleteDocument(long id) {
        return jdbc.update("DELETE FROM rag_document WHERE id = ?", id) == 1;
    }

    @Transactional
    public long save(String sha, String filename, String label, List<DocumentParser.Passage> chunks,
                     List<float[]> vectors, String embeddingModel, int embeddingDimension) {
        if (chunks.size() != vectors.size() || embeddingModel == null || embeddingModel.isBlank()
                || embeddingDimension != 1024
                || vectors.stream().anyMatch(vector -> vector == null || vector.length != embeddingDimension)) {
            throw new IllegalArgumentException("RAG chunks and embeddings do not match the embedding contract");
        }
        List<Long> inserted = jdbc.query("""
                INSERT INTO rag_document(sha256, source_name, category, embedding_model, embedding_dimension)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (sha256) DO UPDATE SET source_name = EXCLUDED.source_name,
                    category = EXCLUDED.category, embedding_model = EXCLUDED.embedding_model,
                    embedding_dimension = EXCLUDED.embedding_dimension
                RETURNING id
                """, (rs, n) -> rs.getLong(1), sha, filename, label, embeddingModel, embeddingDimension);
        if (inserted.isEmpty()) throw new IllegalStateException("Could not save RAG document");
        long id = inserted.get(0);
        jdbc.update("DELETE FROM rag_chunk WHERE document_id = ?", id);
        for (int i = 0; i < chunks.size(); i++) {
            var chunk = chunks.get(i);
            jdbc.update("""
                    INSERT INTO rag_chunk(document_id, position, page, content, embedding)
                    VALUES (?, ?, ?, ?, CAST(? AS vector))
                    """, id, i, chunk.page(), chunk.text(), Arrays.toString(vectors.get(i)));
        }
        return id;
    }


    public List<Hit> search(float[] vector, double threshold, MetadataFilter filter, int limit,
                            String embeddingModel, int embeddingDimension) {
        String category = filter == null ? null : filter.categoryName();
        return jdbc.query("""
                SELECT c.id, d.source_name, c.page, c.content
                FROM rag_chunk c JOIN rag_document d ON c.document_id = d.id
                CROSS JOIN (SELECT CAST(? AS vector) AS embedding) q
                WHERE c.embedding <=> q.embedding <= ?
                  AND (CAST(? AS text) IS NULL OR d.category = ?)
                  AND (d.embedding_model IS NULL OR
                       (d.embedding_model = ? AND d.embedding_dimension = ?))
                ORDER BY c.embedding <=> q.embedding, c.id LIMIT ?
                """, PgVectorStore::map, Arrays.toString(vector), 1 - threshold, category, category,
                embeddingModel, embeddingDimension, limit);
    }

    public List<Hit> keywordSearch(String question, MetadataFilter filter, int limit,
                                   String embeddingModel, int embeddingDimension) {
        String category = filter == null ? null : filter.categoryName();
        return jdbc.query("""
                SELECT c.id, d.source_name, c.page, c.content
                FROM rag_chunk c JOIN rag_document d ON c.document_id = d.id
                CROSS JOIN (SELECT websearch_to_tsquery('simple', ?) AS terms) q
                WHERE c.search_terms @@ q.terms
                  AND (CAST(? AS text) IS NULL OR d.category = ?)
                  AND (d.embedding_model IS NULL OR
                       (d.embedding_model = ? AND d.embedding_dimension = ?))
                ORDER BY ts_rank_cd(c.search_terms, q.terms) DESC, c.id LIMIT ?
                """, PgVectorStore::map, question, category, category, embeddingModel, embeddingDimension, limit);
    }

    public List<Hit> exactSearch(String sourceNamePattern, String query, MetadataFilter filter, int limit) {
        String category = filter == null ? null : filter.categoryName();
        return jdbc.query("""
                WITH terms AS (SELECT websearch_to_tsquery('simple', ?) AS value),
                matching AS (
                    SELECT c.id, c.document_id, c.position, ts_rank_cd(c.search_terms, terms.value) AS rank
                    FROM rag_chunk c JOIN rag_document d ON c.document_id = d.id CROSS JOIN terms
                    WHERE regexp_replace(lower(d.source_name), '[^a-z0-9]+', ' ', 'g') ~ ?
                      AND c.search_terms @@ terms.value
                      AND (CAST(? AS text) IS NULL OR d.category = ?)
                ), target AS (
                    SELECT id, document_id, position FROM matching
                    ORDER BY rank DESC, id LIMIT 1
                )
                SELECT c.id, d.source_name, c.page, c.content
                FROM target t
                JOIN rag_chunk c ON c.document_id = t.document_id
                JOIN rag_document d ON d.id = c.document_id
                WHERE c.position BETWEEN t.position - 8 AND t.position + 2
                ORDER BY (c.id = t.id) DESC, ABS(c.position - t.position), c.position
                LIMIT ?
                """, PgVectorStore::map, query, sourceNamePattern, category, category, limit);
    }

    private static Hit map(ResultSet row, int index) throws SQLException {
        return new Hit(new Source(row.getLong("id"), row.getString("source_name"),
                row.getObject("page", Integer.class)), row.getString("content"));
    }
}
