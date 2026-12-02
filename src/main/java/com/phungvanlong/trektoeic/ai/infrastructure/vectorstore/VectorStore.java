package com.phungvanlong.trektoeic.ai.infrastructure.vectorstore;

import com.phungvanlong.trektoeic.ai.ingestion.DocumentParser;
import com.phungvanlong.trektoeic.ai.retrieval.MetadataFilter;
import java.util.List;

public interface VectorStore {
    record DocumentSummary(long id, String sourceName, String category, long chunkCount) {}
    record EmbeddingContract(String model, Integer dimension) {}
    record Source(long chunkId, String document, Integer page, String category, String exam, Integer year,
                  Integer testNumber, Integer partNumber, Integer questionNumber, String chunkType) {
        public Source(long chunkId, String document, Integer page) {
            this(chunkId, document, page, null, null, null, null, null, null, null);
        }
    }
    record Hit(Source source, String text) {}

    Long find(String sha);

    EmbeddingContract embeddingContract(long documentId);

    List<DocumentSummary> documents(int page, int size);

    long documentCount();

    DocumentSummary document(long id);

    boolean updateDocument(long id, String name, String category);

    boolean deleteDocument(long id);

    long save(String sha, String filename, String label, List<DocumentParser.Passage> chunks,
              List<float[]> vectors, String embeddingModel, int embeddingDimension);

    List<Hit> search(float[] vector, double threshold, MetadataFilter filter, int limit,
                     String embeddingModel, int embeddingDimension);

    List<Hit> keywordSearch(String question, MetadataFilter filter, int limit,
                            String embeddingModel, int embeddingDimension);

    List<Hit> findByIds(List<Long> chunkIds);

}
