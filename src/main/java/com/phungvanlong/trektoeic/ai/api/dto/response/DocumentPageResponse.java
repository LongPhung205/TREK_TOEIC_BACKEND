package com.phungvanlong.trektoeic.ai.api.dto.response;

import lombok.*;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.ai.infrastructure.vectorstore.VectorStore.DocumentSummary;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentPageResponse {
    private List<DocumentSummary> items;
    private long total;
    private int page;
    private int size;
}
