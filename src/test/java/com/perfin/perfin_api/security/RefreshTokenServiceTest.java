package com.perfin.perfin_api.security;

import com.perfin.perfin_api.exception.UnauthorizedException;
import com.perfin.perfin_api.security.dto.IssuedRefreshToken;
import com.perfin.perfin_api.security.dto.RefreshResult;
import com.perfin.perfin_api.security.model.RefreshToken;
import com.perfin.perfin_api.security.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RefreshTokenService")
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private TokenCrypto tokenCrypto;

    @Mock
    private JwtService jwtService;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(
                "access-secret",
                "refresh-secret",
                Duration.ofMinutes(5),
                Duration.ofDays(7),
                "refresh_token",
                false
        );
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, tokenCrypto, properties, jwtService);
    }

    @Nested
    @DisplayName("createRefreshToken")
    class CreateRefreshToken {

        @Test
        @DisplayName("should generate, hash, persist, and return raw refresh token")
        void should_createAndPersistRefreshToken() {
            UUID userId = UUID.randomUUID();
            when(tokenCrypto.generateRandomToken()).thenReturn("raw-token");
            when(tokenCrypto.hashToken("raw-token")).thenReturn("hashed-token");

            IssuedRefreshToken issued = refreshTokenService.createRefreshToken(userId);

            assertThat(issued.rawToken()).isEqualTo("raw-token");
            assertThat(issued.expiresAt()).isAfter(Instant.now().plus(Duration.ofDays(6)));
            verify(refreshTokenRepository).save(eq(userId), eq("hashed-token"), any(UUID.class), eq(issued.expiresAt()));
        }
    }

    @Nested
    @DisplayName("rotateRefreshToken")
    class RotateRefreshToken {

        @Test
        @DisplayName("should throw UnauthorizedException when token hash is not found")
        void should_throwUnauthorized_when_tokenUnknown() {
            when(tokenCrypto.hashToken("unknown-raw")).thenReturn("unknown-hash");
            when(refreshTokenRepository.findByTokenHashForUpdate("unknown-hash")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken("unknown-raw"))
                    .isInstanceOf(UnauthorizedException.class)
                    .hasMessage("Unauthorized, Sign in again");
        }

        @Test
        @DisplayName("should revoke entire token family and throw when token was already revoked")
        void should_revokeFamilyAndThrow_when_tokenAlreadyRevoked() {
            UUID familyId = UUID.randomUUID();
            RefreshToken revokedToken = new RefreshToken(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    "reused-hash",
                    familyId,
                    Instant.now().plusSeconds(3600),
                    Instant.now().minusSeconds(100),
                    Instant.now().minusSeconds(10),
                    UUID.randomUUID()
            );

            when(tokenCrypto.hashToken("reused-raw")).thenReturn("reused-hash");
            when(refreshTokenRepository.findByTokenHashForUpdate("reused-hash")).thenReturn(Optional.of(revokedToken));

            assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken("reused-raw"))
                    .isInstanceOf(UnauthorizedException.class)
                    .hasMessage("You are logged out because of suspicious activity. Sign in again");

            verify(refreshTokenRepository).revokeFamily(eq(familyId), any(Instant.class));
            verify(refreshTokenRepository, never()).save(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should revoke expired token and throw UnauthorizedException")
        void should_revokeTokenAndThrow_when_tokenExpired() {
            UUID tokenId = UUID.randomUUID();
            RefreshToken expiredToken = new RefreshToken(
                    tokenId,
                    UUID.randomUUID(),
                    "expired-hash",
                    UUID.randomUUID(),
                    Instant.now().minusSeconds(5),
                    Instant.now().minusSeconds(3600),
                    null,
                    null
            );

            when(tokenCrypto.hashToken("expired-raw")).thenReturn("expired-hash");
            when(refreshTokenRepository.findByTokenHashForUpdate("expired-hash")).thenReturn(Optional.of(expiredToken));

            assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken("expired-raw"))
                    .isInstanceOf(UnauthorizedException.class)
                    .hasMessage("Unauthorized, Sign in again");

            verify(refreshTokenRepository).revoke(eq(tokenId), any(Instant.class), isNull());
            verify(refreshTokenRepository, never()).save(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should issue replacement token in same family and revoke old token when valid")
        void should_rotateToken_when_valid() {
            UUID oldTokenId = UUID.randomUUID();
            UUID newTokenId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            RefreshToken validToken = new RefreshToken(
                    oldTokenId,
                    userId,
                    "old-hash",
                    familyId,
                    Instant.now().plusSeconds(3600),
                    Instant.now().minusSeconds(60),
                    null,
                    null
            );

            when(tokenCrypto.hashToken("old-raw")).thenReturn("old-hash");
            when(refreshTokenRepository.findByTokenHashForUpdate("old-hash")).thenReturn(Optional.of(validToken));
            when(tokenCrypto.generateRandomToken()).thenReturn("new-raw");
            when(tokenCrypto.hashToken("new-raw")).thenReturn("new-hash");
            when(refreshTokenRepository.save(eq(userId), eq("new-hash"), eq(familyId), any(Instant.class)))
                    .thenReturn(newTokenId);
            when(jwtService.generateAccessToken(userId.toString())).thenReturn("new-access-jwt");

            RefreshResult result = refreshTokenService.rotateRefreshToken("old-raw");

            assertThat(result.newRawToken()).isEqualTo("new-raw");
            assertThat(result.accessToken()).isEqualTo("new-access-jwt");
            verify(refreshTokenRepository).revoke(eq(oldTokenId), any(Instant.class), eq(newTokenId));
        }
    }

    @Nested
    @DisplayName("revokeRefreshToken")
    class RevokeRefreshToken {

        @Test
        @DisplayName("should ignore null or blank tokens")
        void should_doNothing_when_tokenNullOrBlank() {
            refreshTokenService.revokeRefreshToken(null);
            refreshTokenService.revokeRefreshToken("   ");

            verifyNoInteractions(tokenCrypto, refreshTokenRepository);
        }

        @Test
        @DisplayName("should hash and revoke non-blank token")
        void should_revokeByHash_when_tokenProvided() {
            when(tokenCrypto.hashToken("raw-token")).thenReturn("hashed-token");

            refreshTokenService.revokeRefreshToken("raw-token");

            verify(refreshTokenRepository).revokeByTokenHash("hashed-token");
        }
    }
}
