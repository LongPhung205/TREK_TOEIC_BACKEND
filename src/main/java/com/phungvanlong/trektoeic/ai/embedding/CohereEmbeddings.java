package com.phungvanlong.trektoeic.ai.embedding;

import com.phungvanlong.trektoeic.ai.exception.RagUnavailableException;
import com.phungvanlong.trektoeic.ai.config.RagConfig;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
public class CohereEmbeddings {
    public static final int DIMENSION = 1024;
    private static final Logger log = LoggerFactory.getLogger(CohereEmbeddings.class);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json;
    private final String key;
    private final String model;

    CohereEmbeddings(ObjectMapper json, Environment env) {
        this.json = json;
        key = RagConfig.required(env, "cohere.api.key");
        model = RagConfig.required(env, "cohere.embedding.model");
    }

    public String modelName() {
        return model;
    }

    public List<float[]> documents(List<String> texts) {
        List<float[]> result = new ArrayList<>(texts.size());
        for (int start = 0; start < texts.size(); start += 64) {
            result.addAll(embed(texts.subList(start, Math.min(start + 64, texts.size())), "search_document"));
        }
        return result;
    }

    public float[] query(String text) {
        return embed(List.of(text), "search_query").get(0);
    }

    private List<float[]> embed(List<String> texts, String inputType) {
        try {
            String body = json.writeValueAsString(Map.of("texts", texts, "model", model,
                    "input_type", inputType, "embedding_types", List.of("float"), "output_dimension", DIMENSION));
            var request = HttpRequest.newBuilder(URI.create("https://api.cohere.com/v2/embed"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("Cohere embedding request failed with HTTP status {}", response.statusCode());
                throw new RagUnavailableException();
            }
            JsonNode vectors = json.readTree(response.body()).path("embeddings").path("float");
            if (!vectors.isArray() || vectors.size() != texts.size()) {
                log.warn("Cohere embedding response had an invalid vector count");
                throw new RagUnavailableException();
            }
            List<float[]> result = new ArrayList<>(vectors.size());
            for (JsonNode vector : vectors) {
                if (!vector.isArray() || vector.size() != DIMENSION) {
                    log.warn("Cohere embedding response had an invalid vector dimension");
                    throw new RagUnavailableException();
                }
                float[] values = new float[DIMENSION];
                for (int i = 0; i < values.length; i++) {
                    values[i] = (float) vector.get(i).asDouble(Double.NaN);
                    if (!Float.isFinite(values[i])) {
                        log.warn("Cohere embedding response contained a non-finite value");
                        throw new RagUnavailableException();
                    }
                }
                result.add(values);
            }
            return result;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Cohere embedding request was interrupted");
            throw new RagUnavailableException();
        } catch (IOException ex) {
            log.warn("Cohere embedding request failed ({})", ex.getClass().getSimpleName());
            throw new RagUnavailableException();
        }
    }
}
