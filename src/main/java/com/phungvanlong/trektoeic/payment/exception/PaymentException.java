package com.phungvanlong.trektoeic.payment.exception;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;

public class PaymentException extends AppException {
    private static final long serialVersionUID = 1L;

    public PaymentException(String message) {
        super(ErrorCode.VALIDATION_FAILED, message);
    }
}
