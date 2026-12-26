package com.phungvanlong.trektoeic.ai.config;

import com.phungvanlong.trektoeic.ai.generation.MuseAiService;
import dev.langchain4j.model.chat.Capability;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import com.phungvanlong.trektoeic.learning.ai.AvailabilityChat;
import com.phungvanlong.trektoeic.learning.ai.AvailabilityTools;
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
    OpenAiChatModel museApiModel(Environment env) {
        long timeoutSeconds = env.getProperty("muse.api.timeout-seconds", Long.class, 90L);
        return muse(env, "muse.api.model", Duration.ofSeconds(timeoutSeconds));
    }

    @Bean("museAiService")
    MuseAiService museAiService(@Qualifier("museApiModel") OpenAiChatModel model) {
        return AiServices.builder(MuseAiService.class).chatModel(model).build();
    }

    @Bean
    AvailabilityChat availabilityChat(@Qualifier("museApiModel") OpenAiChatModel model, AvailabilityTools tools) {
        return AiServices.builder(AvailabilityChat.class)
                .chatModel(model)
                .tools(tools)
                .toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
                .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
                .build();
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
