package com.phungvanlong.trektoeic.ai.config;

import com.phungvanlong.trektoeic.ai.generation.MuseAiService;
import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "rag.enabled", havingValue = "true")
class MuseConfig {
    @Bean
    OpenAiChatModel museStandard(Environment env) {
        long timeoutSeconds = env.getProperty(
                "muse.answer-timeout-seconds",
                Long.class,
                env.getProperty("MUSE_ANSWER_TIMEOUT_SECONDS", Long.class, 90L));
        return muse(env, "muse.api.model", Duration.ofSeconds(timeoutSeconds));
    }

    @Bean
    OpenAiChatModel museContributor(Environment env) {
        long timeoutSeconds = env.getProperty(
                "muse.contributor-timeout-seconds",
                Long.class,
                env.getProperty("MUSE_CONTRIBUTOR_TIMEOUT_SECONDS", Long.class, 15L));
        return muse(env, "muse.api.contributor-model", Duration.ofSeconds(timeoutSeconds));
    }

    @Bean("museStandardAiService")
    MuseAiService museStandardAiService(@Qualifier("museStandard") OpenAiChatModel model) {
        return AiServices.builder(MuseAiService.class).chatModel(model).build();
    }

    @Bean("museContributorAiService")
    MuseAiService museContributorAiService(@Qualifier("museContributor") OpenAiChatModel model) {
        return AiServices.builder(MuseAiService.class).chatModel(model).build();
    }

    private OpenAiChatModel muse(Environment env, String model, Duration timeout) {
        return OpenAiChatModel.builder()
                .baseUrl(RagConfig.required(env, "muse.api.base-url"))
                .apiKey(RagConfig.required(env, "muse.api.key"))
                .modelName(RagConfig.required(env, model))
                .timeout(timeout)
                .maxRetries(0)
                .supportedCapabilities(Capability.RESPONSE_FORMAT_JSON_SCHEMA)
                .strictJsonSchema(Boolean.TRUE)
                .build();
    }

}
