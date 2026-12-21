package com.phungvanlong.trektoeic.common.util;

import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Static utility for resolving localized messages anywhere in the application.
 */
@Slf4j
@Component
public class MessageUtils {

    private static MessageSource messageSource;

    public MessageUtils(MessageSource messageSource) {
        MessageUtils.messageSource = messageSource;
    }

    /**
     * Get localized message using the current request's Locale.
     */
    public static String getMessage(String code, Object... args) {
        return getMessage(code, LocaleContextHolder.getLocale(), args);
    }

    /**
     * Get localized message with explicit Locale.
     */
    public static String getMessage(String code, Locale locale, Object... args) {
        if (messageSource == null) {
            log.warn("MessageSource is not initialized, returning raw code: {}", code);
            return code;
        }
        try {
            return messageSource.getMessage(code, args, code, locale != null ? locale : LocaleContextHolder.getLocale());
        } catch (Exception ex) {
            log.warn("Could not resolve message for code '{}': {}", code, ex.getMessage());
            return code;
        }
    }

    /**
     * Overload supporting args array first and Locale last.
     */
    public static String getMessage(String code, Object[] args, Locale locale) {
        return getMessage(code, locale, args);
    }
}

