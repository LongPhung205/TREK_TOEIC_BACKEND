package com.phungvanlong.trektoeic.learning.ai;

import com.phungvanlong.trektoeic.learning.dto.request.CreateRemediationPlanRequest.AvailabilitySlotRequest;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class AvailabilityTools {
    private final ThreadLocal<List<AvailabilitySlotRequest>> parsed = new ThreadLocal<>();

    @Tool("Submit the weekly availability slots you extracted from the learner message. Use ISO day names MONDAY through SUNDAY, local 24-hour start time and duration in minutes. Never invent slots; ask a follow-up if day, start time or duration is missing.")
    public String confirmParsedAvailability(List<AvailabilitySlotRequest> slots) {
        parsed.set(slots);
        return "Availability captured for learner review. These slots are only a preview and have not been saved.";
    }

    public List<AvailabilitySlotRequest> consume() {
        List<AvailabilitySlotRequest> result = parsed.get();
        parsed.remove();
        return result;
    }
}
