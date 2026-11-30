package com.phungvanlong.trektoeic.ai.generation;

import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.request.json.JsonAnyOfSchema;
import dev.langchain4j.model.chat.request.json.JsonArraySchema;
import dev.langchain4j.model.chat.request.json.JsonBooleanSchema;
import dev.langchain4j.model.chat.request.json.JsonEnumSchema;
import dev.langchain4j.model.chat.request.json.JsonIntegerSchema;
import dev.langchain4j.model.chat.request.json.JsonNullSchema;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchema;
import dev.langchain4j.model.chat.request.json.JsonSchemaElement;
import dev.langchain4j.model.chat.request.json.JsonStringSchema;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Strict Muse response contracts translated by LangChain4j into response_format=json_schema. */
public final class StructuredOutputSchema {
    private static final JsonObjectSchema GENERAL_CHAT = object(Map.of("answer", string()));
    private static final JsonObjectSchema GROUNDED = groundedSchema();

    private StructuredOutputSchema() {}

    public static ResponseFormat forTask(String task) {
        boolean general = "general_chat".equals(task);
        JsonObjectSchema schema = general ? GENERAL_CHAT
                : "query_rewrite".equals(task) ? queryRewriteSchema() : GROUNDED;
        return ResponseFormat.builder()
                .type(ResponseFormatType.JSON)
                .jsonSchema(JsonSchema.builder()
                        .name(general ? "trek_toeic_general_chat"
                                : "query_rewrite".equals(task) ? "trek_toeic_query_rewrite"
                                        : "trek_toeic_grounded_answer")
                        .rootElement(schema)
                        .build())
                .build();
    }

    public static ChatRequestParameters parametersForTask(String task) {
        return OpenAiChatRequestParameters.builder()
                .responseFormat(forTask(task))
                .build();
    }

    private static JsonObjectSchema queryRewriteSchema() {
        var intent = JsonEnumSchema.builder()
                .enumValues("TOEIC_EXPLANATION", "COMPLEX_QUESTION", "OTHER")
                .build();
        var category = JsonEnumSchema.builder()
                .enumValues("GRAMMAR", "VOCABULARY", "LISTENING", "READING", "TEST_STRATEGY", "OTHER")
                .build();
        return object(Map.of(
                "intent", intent,
                "categoryHint", nullable(category),
                "retrievalQuery", string()));
    }

    private static JsonObjectSchema groundedSchema() {
        var evidence = object(Map.of("chunkId", integer(), "quote", string()));
        var claim = object(Map.of(
                "claimId", nullable(string()),
                "text", string(),
                "claimType", string(),
                "citations", array(evidence)));
        var languageItem = object(Map.of(
                "term", nullable(string()),
                "meaning", nullable(string()),
                "explanation", nullable(string())));
        var languageAnalysis = object(Map.of(
                "actionMeaning", nullable(string()),
                "vocabulary", array(languageItem),
                "grammar", array(languageItem)));
        var comparisonWithAnswer = object(Map.of(
                "correctOption", nullable(string()),
                "correctOptionText", nullable(string()),
                "difference", nullable(string()),
                "reasonNotCorrect", nullable(string())));
        var optionAnalysis = object(Map.ofEntries(
                Map.entry("option", nullable(string())),
                Map.entry("optionText", nullable(string())),
                Map.entry("translation", nullable(string())),
                Map.entry("keyStatus", nullable(string())),
                Map.entry("verificationStatus", nullable(string())),
                Map.entry("isCorrect", nullable(bool())),
                Map.entry("errorType", nullable(string())),
                Map.entry("explanation", nullable(string())),
                Map.entry("languageAnalysis", nullable(languageAnalysis)),
                Map.entry("comparisonWithCorrectAnswer", nullable(comparisonWithAnswer)),
                Map.entry("evidence", array(evidence))));
        var teachingItem = object(Map.of(
                "term", nullable(string()),
                "meaning", nullable(string()),
                "example", nullable(string()),
                "explanation", nullable(string())));
        var teachingContent = object(Map.of(
                "vocabulary", array(teachingItem),
                "grammar", array(teachingItem),
                "learningStrategy", array(string()),
                "examTip", nullable(string()),
                "takeaway", nullable(string())));
        var explanationDetail = object(Map.of(
                "text", nullable(string()),
                "translation", nullable(string()),
                "evidence", array(evidence)));
        var limitation = object(Map.of("type", string(), "message", string()));
        var questionComparison = object(Map.of(
                "questionNumber", nullable(integer()),
                "questionType", nullable(string()),
                "description", nullable(string())));
        var comparison = object(Map.of(
                "questions", array(questionComparison),
                "summary", nullable(string())));
        var questionTypeResult = object(Map.of(
                "questionNumber", nullable(integer()),
                "questionType", nullable(string()),
                "questionTypeLabel", nullable(string()),
                "evidence", array(evidence)));
        var explanation = object(Map.ofEntries(
                Map.entry("questionNumber", nullable(integer())),
                Map.entry("correctAnswer", nullable(string())),
                Map.entry("answerStatus", nullable(string())),
                Map.entry("correctExplanation", nullable(explanationDetail)),
                Map.entry("optionAnalysis", array(optionAnalysis)),
                Map.entry("teachingContent", nullable(teachingContent)),
                Map.entry("questionType", nullable(string())),
                Map.entry("questionTypeLabel", nullable(string())),
                Map.entry("comparison", nullable(comparison)),
                Map.entry("sourceLimitations", array(limitation)),
                Map.entry("questionClassifications", array(questionTypeResult))));
        return object(Map.of("claims", array(claim), "explanation", nullable(explanation)));
    }

    private static JsonObjectSchema object(Map<String, JsonSchemaElement> properties) {
        return JsonObjectSchema.builder()
                .addProperties(new LinkedHashMap<>(properties))
                .required(properties.keySet().toArray(String[]::new))
                .additionalProperties(false)
                .build();
    }

    private static JsonArraySchema array(JsonSchemaElement item) {
        return JsonArraySchema.builder().items(item).build();
    }

    private static JsonSchemaElement nullable(JsonSchemaElement value) {
        return JsonAnyOfSchema.builder().anyOf(List.of(value, new JsonNullSchema())).build();
    }

    private static JsonStringSchema string() {
        return JsonStringSchema.builder().build();
    }

    private static JsonIntegerSchema integer() {
        return JsonIntegerSchema.builder().build();
    }

    private static JsonBooleanSchema bool() {
        return JsonBooleanSchema.builder().build();
    }
}
