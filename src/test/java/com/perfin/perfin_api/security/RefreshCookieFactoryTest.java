package com.perfin.perfin_api.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RefreshCookieFactory")
class RefreshCookieFactoryTest {

    @Test
    @DisplayName("should create HttpOnly Strict refresh cookie with configured attributes")
    void should_createCookieWithExpectedAttributes_when_rawTokenProvided() {
        JwtProperties properties = new JwtProperties(
                "access-secret",
                "refresh-secret",
                Duration.ofMinutes(5),
                Duration.ofDays(7),
                "refresh_token",
                true
        );
        RefreshCookieFactory factory = new RefreshCookieFactory(properties);

        ResponseCookie cookie = factory.create("raw-refresh-token");

        assertThat(cookie.getName()).isEqualTo("refresh_token");
        assertThat(cookie.getValue()).isEqualTo("raw-refresh-token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ofDays(7));
    }

    @Test
    @DisplayName("should create cleared cookie with empty value and zero maxAge")
    void should_createClearedCookie_when_clearCalled() {
        JwtProperties properties = new JwtProperties(
                "access-secret",
                "refresh-secret",
                Duration.ofMinutes(5),
                Duration.ofDays(7),
                "refresh_token",
                false
        );
        RefreshCookieFactory factory = new RefreshCookieFactory(properties);

        ResponseCookie cookie = factory.clear();

        assertThat(cookie.getName()).isEqualTo("refresh_token");
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isFalse();
        assertThat(cookie.getSameSite()).isEqualTo("Strict");
        assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
        assertThat(cookie.getMaxAge()).isEqualTo(Duration.ZERO);
    }
}
