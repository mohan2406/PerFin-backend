package com.perfin.perfin_api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties (
        String accessTokenSecret,
        String refreshTokenSecret,
        Duration accessTokenExpiration,
        Duration refreshTokenExpiration,
        String refreshTokenCookieName,
        boolean secureCookie
) {}
