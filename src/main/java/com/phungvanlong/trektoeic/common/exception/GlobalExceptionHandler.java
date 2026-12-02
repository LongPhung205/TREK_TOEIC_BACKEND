package com.phungvanlong.trektoeic.common.exception;

import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.ConstraintViolation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Centralized exception handling across all controllers with
 * internationalization (i18n).
 */
@Slf4j
@Hidden
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String ERROR_PREFIX = "error.";

    private final MessageSource messageSource;

    public GlobalExceptionHandler() {
        this.messageSource = null;
    }

    @Autowired(required = false)
    public GlobalExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    private String resolveMessage(String code, Object[] args, String defaultMessage, Locale locale) {
        if (messageSource == null) {
            return defaultMessage;
        }
        try {
            Locale targetLocale = locale != null ? locale : LocaleContextHolder.getLocale();
            return messageSource.getMessage(code, args, defaultMessage, targetLocale);
        } catch (Exception ex) {
            return defaultMessage;
        }
    }

    public ResponseEntity<ApiResponse<Void>> handleAppException(AppException ex) {
        return handleAppException(ex, LocaleContextHolder.getLocale());
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Void>> handleAppException(AppException ex, Locale locale) {
        log.warn("AppException occurred: code={}, message={}", ex.getErrorCode().getCode(), ex.getMessage());
        ErrorCode errorCode = ex.getErrorCode();
        String message = resolveMessage(ERROR_PREFIX + errorCode.getCode(), null, ex.getMessage(), locale);
        ApiResponse<Void> response = ApiResponse.error(errorCode.getCode(), message);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }

    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationException(
            MethodArgumentNotValidException ex) {
        return handleValidationException(ex, LocaleContextHolder.getLocale());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationException(
            MethodArgumentNotValidException ex, Locale locale) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = (error instanceof FieldError fieldError) ? fieldError.getField() : error.getObjectName();
            String fieldLabel = resolveMessage("field." + fieldName, null, fieldName, locale);

            Object[] args = extractValidationArgs(error, fieldLabel);
            String resolvedMessage = resolveValidationErrorMessage(error.getDefaultMessage(), args, locale);

            errors.put(fieldName, resolvedMessage);
        });

        log.warn("Validation failed for request: {}", errors);

        String mainMessage = resolveMessage(ERROR_PREFIX + ErrorCode.VALIDATION_FAILED.getCode(), null,
                "Dữ liệu gửi lên không đúng định dạng", locale);
        if (!errors.isEmpty()) {
            mainMessage += ": " + errors.values().iterator().next();
        }

        ApiResponse<Map<String, String>> response = ApiResponse.<Map<String, String>>builder()
                .code(ErrorCode.VALIDATION_FAILED.getCode())
                .message(mainMessage)
                .data(errors)
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    private Object[] extractValidationArgs(ObjectError error, String fieldLabel) {
        if (error instanceof FieldError fieldError) {
            try {
                ConstraintViolation<?> violation = fieldError.unwrap(ConstraintViolation.class);
                Map<String, Object> attributes = violation.getConstraintDescriptor().getAttributes();
                if (attributes.containsKey("min") && attributes.containsKey("max")) {
                    return extractMinMaxArgs(fieldLabel, attributes);
                } else if (attributes.containsKey("value")) {
                    return new Object[] { fieldLabel, attributes.get("value") };
                }
            } catch (Exception ignored) {
                // Fallback using single argument {fieldLabel}
            }
        }
        return new Object[] { fieldLabel };
    }

    private Object[] extractMinMaxArgs(String fieldLabel, Map<String, Object> attributes) {
        int min = ((Number) attributes.get("min")).intValue();
        long max = ((Number) attributes.get("max")).longValue();
        if (min > 0 && max < Integer.MAX_VALUE) {
            return new Object[] { fieldLabel, min, max };
        } else if (max < Integer.MAX_VALUE) {
            return new Object[] { fieldLabel, max };
        } else if (min > 0) {
            return new Object[] { fieldLabel, min };
        }
        return new Object[] { fieldLabel, min, max };
    }

    private String resolveValidationErrorMessage(String defaultMessage, Object[] args, Locale locale) {
        if (defaultMessage != null && defaultMessage.startsWith("{") && defaultMessage.endsWith("}")) {
            String code = defaultMessage.substring(1, defaultMessage.length() - 1);
            return resolveMessage(code, args, defaultMessage, locale);
        } else if (defaultMessage != null) {
            return resolveMessage(defaultMessage, args, defaultMessage, locale);
        }
        return defaultMessage;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotReadable(HttpMessageNotReadableException ex, Locale locale) {
        log.warn("Payload not readable: {}", ex.getMessage());
        String msg = resolveMessage(ERROR_PREFIX + ErrorCode.VALIDATION_FAILED.getCode(), null,
                "Dữ liệu JSON gửi lên không đúng định dạng hoặc thiếu trường bắt buộc", locale);
        ApiResponse<Void> response = ApiResponse.error(ErrorCode.VALIDATION_FAILED.getCode(), msg);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex, Locale locale) {
        log.warn("Bad credentials error: {}", ex.getMessage());
        ErrorCode errorCode = ErrorCode.INVALID_CREDENTIALS;
        String msg = resolveMessage(ERROR_PREFIX + errorCode.getCode(), null, errorCode.getMessage(), locale);
        ApiResponse<Void> response = ApiResponse.error(errorCode.getCode(), msg);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex, Locale locale) {
        log.warn("Access denied error: {}", ex.getMessage());
        ErrorCode errorCode = ErrorCode.ACCESS_DENIED;
        String msg = resolveMessage(ERROR_PREFIX + errorCode.getCode(), null, errorCode.getMessage(), locale);
        ApiResponse<Void> response = ApiResponse.error(errorCode.getCode(), msg);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex,
            Locale locale) {
        log.warn("Max upload size exceeded: {}", ex.getMessage());
        ErrorCode errorCode = ErrorCode.FILE_TOO_LARGE;
        String msg = resolveMessage(ERROR_PREFIX + errorCode.getCode(), null, errorCode.getMessage(), locale);
        ApiResponse<Void> response = ApiResponse.error(errorCode.getCode(), msg);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(NoResourceFoundException ex) {
        log.warn("Static or endpoint resource not found: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error(404,
                "Không tìm thấy tài nguyên hoặc endpoint yêu cầu: " + ex.getResourcePath());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        log.warn("HTTP method not supported: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error(HttpStatus.METHOD_NOT_ALLOWED.value(),
                "Phương thức HTTP không được hỗ trợ: " + ex.getMethod());
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(response);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Method argument type mismatch: name={}, value={}", ex.getName(), ex.getValue());
        String paramName = ex.getName();
        String message = String.format("Tham số '%s' có giá trị không hợp lệ: '%s'", paramName, ex.getValue());
        ApiResponse<Void> response = ApiResponse.error(ErrorCode.INVALID_KEY.getCode(), message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParam(MissingServletRequestParameterException ex) {
        log.warn("Missing request parameter: {}", ex.getParameterName());
        String message = String.format("Thiếu tham số bắt buộc trong yêu cầu: '%s'", ex.getParameterName());
        ApiResponse<Void> response = ApiResponse.error(ErrorCode.INVALID_KEY.getCode(), message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    public ResponseEntity<ApiResponse<Void>> handleGeneralException(Exception ex) {
        return handleGeneralException(ex, LocaleContextHolder.getLocale());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneralException(Exception ex, Locale locale) {
        log.error("Unhandled unexpected exception: ", ex);
        ErrorCode errorCode = ErrorCode.UNCATEGORIZED_EXCEPTION;
        String msg = resolveMessage(ERROR_PREFIX + errorCode.getCode(), null, errorCode.getMessage(), locale);
        ApiResponse<Void> response = ApiResponse.error(errorCode.getCode(), msg);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }
}
