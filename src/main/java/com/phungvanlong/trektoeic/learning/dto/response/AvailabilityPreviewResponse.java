package com.phungvanlong.trektoeic.learning.dto.response;

import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest.AvailabilitySlotRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class AvailabilityPreviewResponse {
    private String reply;
    private List<AvailabilitySlotRequest> slots;
}
