package com.phungvanlong.trektoeic.ai.retrieval;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import com.phungvanlong.trektoeic.ai.ingestion.DocumentParser;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.PgVectorStore;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

@EnabledIfEnvironmentVariable(named = "RAG_TEST_JDBC_URL", matches = ".+")
class HybridSearchDatabaseTest {
    @Test
    void indexesExistingRowsAndFiltersBothBranchesBeforeLimiting() throws Exception {
        try (var connection = DriverManager.getConnection(System.getenv("RAG_TEST_JDBC_URL"),
                System.getenv("RAG_TEST_DB_USER"), System.getenv("RAG_TEST_DB_PASSWORD"))) {
            connection.setAutoCommit(false);
            try {
                String schema = "rag_test_" + UUID.randomUUID().toString().replace("-", "");
                try (var statement = connection.createStatement()) {
                    statement.execute("CREATE SCHEMA " + schema);
                    statement.execute("SET LOCAL search_path TO " + schema + ", public");
                }
                ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V26__create_rag_tables.sql"));
                ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V29__track_rag_embedding_model.sql"));
                var store = new PgVectorStore(new JdbcTemplate(new SingleConnectionDataSource(connection, true)));
                float[] vector = new float[1024];
                vector[0] = 1;
                var chunks = List.of(new DocumentParser.Passage(2,
                        "Pay the invoice today. ETS 2026 Test 1 Part 7 Câu 200."));
                store.save("a".repeat(64), "reading.md", "READING", chunks, List.of(vector), "embed-v4.0", 1024);
                store.save("b".repeat(64), "grammar.md", "GRAMMAR", chunks, List.of(vector), "embed-v4.0", 1024);
                var filter = new MetadataFilter(MetadataFilter.Category.GRAMMAR);
                var before = store.search(vector, 0.45, filter, 1, "embed-v4.0", 1024);
                assertEquals(List.of("grammar.md"), before.stream().map(hit -> hit.source().document()).toList());
                assertEquals(0, store.search(vector, 0.45, filter, 1, "embed-v3.0", 1024).size());

                ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V27__add_rag_hybrid_search.sql"));

                assertEquals(before, store.keywordSearch("invoice", filter, 1, "embed-v4.0", 1024));
                assertEquals(before, store.search(vector, 0.45, filter, 1, "embed-v4.0", 1024));
                assertEquals(0, store.keywordSearch("unrelated", filter, 1, "embed-v4.0", 1024).size());
                var examQuestion = store.keywordSearch("ETS 2026 Test 1 Part 7 Câu 200",
                        new MetadataFilter(MetadataFilter.Category.READING), 5, "embed-v4.0", 1024);
                assertEquals(List.of("reading.md"), examQuestion.stream()
                        .map(hit -> hit.source().document()).toList());
            } finally {
                connection.rollback();
            }
        }
    }
}
