package com.phungvanlong.trektoeic.ai.api.dto.response;

import lombok.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CitationResponse {
    private long chunkId;
    private String document;
    private Integer page;
}
