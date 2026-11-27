package com.phungvanlong.trektoeic.ai.exception;

public final class RagUnavailableException extends RuntimeException {
    public RagUnavailableException() {
        super("RAG provider temporarily unavailable");
    }
}
