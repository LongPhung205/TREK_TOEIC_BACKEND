package com.phungvanlong.trektoeic.ai.generation;

import lombok.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.phungvanlong.trektoeic.ai.context.CitationBuilder;

@Data
@NoArgsConstructor
public class MuseGroundedResponse {
    private List<CitationBuilder.Claim> claims = new ArrayList<>();
    private AnswerExplanation explanation;
}
