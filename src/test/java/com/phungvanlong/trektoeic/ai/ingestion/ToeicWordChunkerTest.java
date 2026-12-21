package com.phungvanlong.trektoeic.ai.ingestion;

import static org.junit.jupiter.api.Assertions.*;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

class ToeicWordChunkerTest {
    @Test
    @EnabledIfEnvironmentVariable(named = "TOEIC_DOCX_FIXTURE", matches = ".+")
    void preservesAllQuestionsAndTheirAnswerKeys() throws Exception {
        var chunks = ToeicWordChunker.read(Files.readAllBytes(Path.of(System.getenv("TOEIC_DOCX_FIXTURE"))));
        var pattern = Pattern.compile("(?m)^Câu\\s+(\\d+)\\s*:");
        var ids = new HashSet<Integer>();
        int questionChunks = 0;
        for (var chunk : chunks) {
            var match = pattern.matcher(chunk.text());
            if (!match.find()) continue;
            questionChunks++;
            assertTrue(ids.add(Integer.parseInt(match.group(1))));
            assertFalse(match.find());
            assertTrue(chunk.text().contains("Đáp án đúng:"));
        }
        assertEquals(200, questionChunks);
        assertTrue(IntStream.rangeClosed(1, 200).allMatch(ids::contains));
    }
}
