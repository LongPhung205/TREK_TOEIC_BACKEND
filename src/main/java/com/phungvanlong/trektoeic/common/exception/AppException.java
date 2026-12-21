package com.phungvanlong.trektoeic.common.exception;

import lombok.*;
import lombok.Getter;

/**
 * Custom runtime exception carrying structured ErrorCode.
 */
@Getter
public class AppException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode errorCode;

    public AppException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public AppException(ErrorCode errorCode, String customMessage) {
        super(customMessage);
        this.errorCode = errorCode;
    }
}

