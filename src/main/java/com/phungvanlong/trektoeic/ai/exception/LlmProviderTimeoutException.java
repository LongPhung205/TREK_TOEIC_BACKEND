package com.phungvanlong.trektoeic.ai.exception;

public final class LlmProviderTimeoutException extends RuntimeException {
    public LlmProviderTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
