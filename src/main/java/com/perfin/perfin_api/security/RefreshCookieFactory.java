package com.perfin.perfin_api.security;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RefreshCookieFactory {
    private final JwtProperties properties;

    public RefreshCookieFactory(JwtProperties properties) {
        this.properties = properties;
    }

    public ResponseCookie create(String rawToken) {
        return ResponseCookie
                .from(properties.refreshTokenCookieName(), rawToken)
                .httpOnly(true)
                .secure(properties.secureCookie())
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(properties.refreshTokenExpiration())
                .build();
    }

    public ResponseCookie clear() {
        return ResponseCookie
                .from(properties.refreshTokenCookieName(), "")
                .httpOnly(true)
                .secure(properties.secureCookie())
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}
