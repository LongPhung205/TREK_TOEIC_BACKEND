package com.phungvanlong.trektoeic.ai.exception;

public final class InvalidLlmResponseException extends RuntimeException {
    public InvalidLlmResponseException(String message) {
        super(message);
    }

    public InvalidLlmResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
