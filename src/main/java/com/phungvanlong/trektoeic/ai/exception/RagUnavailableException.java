package com.phungvanlong.trektoeic.ai.exception;

public final class RagUnavailableException extends RuntimeException {
    public RagUnavailableException() {
        super("RAG provider temporarily unavailable");
    }

    public RagUnavailableException(String message) {
        super(message);
    }

    public RagUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
