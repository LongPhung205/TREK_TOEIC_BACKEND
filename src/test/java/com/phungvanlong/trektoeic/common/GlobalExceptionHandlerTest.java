package com.phungvanlong.trektoeic.common;

import static org.junit.jupiter.api.Assertions.*;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void handleAppException_ShouldReturnMatchingStatusCodeAndErrorCode() {
        AppException ex = new AppException(ErrorCode.INVALID_CREDENTIALS);

        ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleAppException(ex);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.INVALID_CREDENTIALS.getCode(), response.getBody().getCode());
        assertEquals(ErrorCode.INVALID_CREDENTIALS.getMessage(), response.getBody().getMessage());
    }

    @Test
    void handleGeneralException_ShouldReturn500AndUncategorizedCode() {
        RuntimeException ex = new RuntimeException("Unexpected error");

        ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleGeneralException(ex);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.UNCATEGORIZED_EXCEPTION.getCode(), response.getBody().getCode());
    }
}

