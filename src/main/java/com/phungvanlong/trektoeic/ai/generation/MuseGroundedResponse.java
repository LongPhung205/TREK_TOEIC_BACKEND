package com.phungvanlong.trektoeic.ai.generation;

import com.phungvanlong.trektoeic.ai.context.CitationBuilder;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class MuseGroundedResponse {
    private List<CitationBuilder.Claim> claims = new ArrayList<>();
    private AnswerExplanation explanation;
}
