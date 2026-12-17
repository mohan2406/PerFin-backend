package com.perfin.perfin_api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtService")
class JwtServiceTest {

    private static final String ACCESS_SECRET = Base64.getEncoder()
            .encodeToString("perfin-test-access-secret-key-32-bytes-minimum!!".getBytes(StandardCharsets.UTF_8));
    private static final String REFRESH_SECRET = Base64.getEncoder()
            .encodeToString("perfin-test-refresh-secret-key-32-bytes-minimum!".getBytes(StandardCharsets.UTF_8));

    private JwtService jwtService;
    private JwtProperties jwtProperties;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties(
                ACCESS_SECRET,
                REFRESH_SECRET,
                Duration.ofMinutes(5),
                Duration.ofDays(7),
                "refresh_token",
                false
        );
        jwtService = new JwtService(jwtProperties);
    }

    @Test
    @DisplayName("should generate valid access token and extract subject and timestamps")
    void should_generateAndValidateToken_when_userIdProvided() {
        String userId = UUID.randomUUID().toString();

        String token = jwtService.generateAccessToken(userId);
        Claims claims = jwtService.validateAndExtractClaims(token);

        assertThat(claims.getSubject()).isEqualTo(userId);
        assertThat(claims.getIssuedAt()).isNotNull();
        assertThat(claims.getExpiration())
                .isAfter(claims.getIssuedAt())
                .isCloseTo(
                        Date.from(claims.getIssuedAt().toInstant().plus(jwtProperties.accessTokenExpiration())),
                        1000L
                );
    }

    @Test
    @DisplayName("should reject tampered token")
    void should_throwJwtException_when_tokenIsTampered() {
        String token = jwtService.generateAccessToken(UUID.randomUUID().toString());
        String tamperedToken = token.substring(0, token.length() - 2) + "aa";

        assertThatThrownBy(() -> jwtService.validateAndExtractClaims(tamperedToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("should reject token signed with different secret")
    void should_throwJwtException_when_tokenSignedWithDifferentKey() {
        SecretKey otherKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(REFRESH_SECRET));
        String foreignToken = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(otherKey, Jwts.SIG.HS256)
                .compact();

        assertThatThrownBy(() -> jwtService.validateAndExtractClaims(foreignToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("should reject expired token")
    void should_throwExpiredJwtException_when_tokenIsExpired() {
        JwtProperties expiredProps = new JwtProperties(
                ACCESS_SECRET,
                REFRESH_SECRET,
                Duration.ofSeconds(-10),
                Duration.ofDays(7),
                "refresh_token",
                false
        );
        JwtService expiredJwtService = new JwtService(expiredProps);
        String expiredToken = expiredJwtService.generateAccessToken(UUID.randomUUID().toString());

        assertThatThrownBy(() -> jwtService.validateAndExtractClaims(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
