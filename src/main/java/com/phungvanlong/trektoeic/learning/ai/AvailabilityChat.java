package com.phungvanlong.trektoeic.learning.ai;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface AvailabilityChat {
    @SystemMessage("You are a scheduling conversation assistant for a TOEIC learning plan. Parse only explicit weekly availability. Call confirmParsedAvailability with the parsed slots when every slot has weekday, start time and duration. Ask concise questions if any required detail is missing. Do not create study plans, scores, diagnoses or questions; backend owns that business logic. Reply in Vietnamese.")
    @UserMessage("Conversation so far: {{history}}\nLearner message: {{message}}")
    String chat(@V("history") String history, @V("message") String message);
}
