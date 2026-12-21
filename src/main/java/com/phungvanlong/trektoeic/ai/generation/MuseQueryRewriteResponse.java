package com.phungvanlong.trektoeic.ai.generation;

import lombok.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class MuseQueryRewriteResponse {
    private String intent;
    private String categoryHint;
    private String retrievalQuery;
}
