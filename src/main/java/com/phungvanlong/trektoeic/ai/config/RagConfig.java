package com.phungvanlong.trektoeic.ai.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
@EnableConfigurationProperties(RagConfig.Retrieval.class)
public class RagConfig {
    @ConfigurationProperties("rag.retrieval")
    public record Retrieval(double minSimilarity, boolean advancedEnabled, Double minRerankScore) {
        public Retrieval {
            if (minRerankScore != null && (!Double.isFinite(minRerankScore)
                    || minRerankScore < 0 || minRerankScore > 1)) {
                throw new IllegalArgumentException("rag.retrieval.min-rerank-score must be between 0 and 1");
            }
            if (!Double.isFinite(minSimilarity) || minSimilarity < 0 || minSimilarity > 1) {
                throw new IllegalArgumentException("rag.retrieval.min-similarity must be between 0 and 1");
            }
        }
    }

    public static String required(Environment env, String name) {
        String value = env.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing configuration: " + name);
        }
        return value;
    }
}
