package com.phungvanlong.trektoeic.ai.api.dto.response;

import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore.DocumentSummary;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentPageResponse {
    private List<DocumentSummary> items;
    private long total;
    private int page;
    private int size;
}
