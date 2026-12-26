package com.phungvanlong.trektoeic.learning.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class PlanBaselineResponse {
    private Long attemptId;
    private String testTitle;
}
