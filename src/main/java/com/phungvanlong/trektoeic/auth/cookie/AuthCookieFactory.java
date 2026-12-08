package com.phungvanlong.trektoeic.auth.cookie;

import org.springframework.http.ResponseCookie;

import java.time.Duration;

/** Shared cookie names and construction rules; authentication flows remain in AuthServiceImpl. */
public final class AuthCookieFactory {

    public static final String ACCESS_COOKIE = "TREK_ACCESS_TOKEN";
    public static final String REFRESH_COOKIE = "TREK_REFRESH_TOKEN";

    private AuthCookieFactory() {
    }

    public static ResponseCookie create(String name, String value, Duration maxAge, boolean secure) {
        ResponseCookie.ResponseCookieBuilder cookie = ResponseCookie.from(name, value == null ? "" : value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/");
        if (maxAge != null) cookie.maxAge(maxAge);
        return cookie.build();
    }

    public static ResponseCookie expire(String name, boolean secure) {
        return create(name, "", Duration.ZERO, secure);
    }
}
