package com.perfin.perfin_api.security;

import com.perfin.perfin_api.exception.UnauthorizedException;
import com.perfin.perfin_api.security.dto.IssuedRefreshToken;
import com.perfin.perfin_api.security.dto.RefreshResult;
import com.perfin.perfin_api.security.model.RefreshToken;
import com.perfin.perfin_api.security.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenCrypto tokenCrypto;
    private final Duration refreshExpiration;
    private final JwtService jwtService;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, TokenCrypto tokenCrypto, JwtProperties jwtProperties, JwtService jwtService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenCrypto = tokenCrypto;
        this.refreshExpiration = jwtProperties.refreshTokenExpiration();
        this.jwtService = jwtService;
    }

    @Transactional
    public IssuedRefreshToken createRefreshToken(UUID userId) {
        String rawToken = tokenCrypto.generateRandomToken();
        String tokenHash = tokenCrypto.hashToken(rawToken);

        UUID familyId = UUID.randomUUID();

        Instant now = Instant.now();
        Instant expiresAt = now.plus(refreshExpiration);

        refreshTokenRepository.save(userId, tokenHash, familyId, expiresAt);

        return new IssuedRefreshToken(rawToken, expiresAt);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RefreshResult rotateRefreshToken(String rawToken) {
        String tokenHash = tokenCrypto.hashToken(rawToken);
        Optional<RefreshToken> optional = refreshTokenRepository.findByTokenHashForUpdate(tokenHash);

        if (optional.isEmpty()) {
            throw new UnauthorizedException("Unauthorized, Sign in again");
        }

        RefreshToken oldToken = optional.get();
        Instant now = Instant.now();

        if (oldToken.getRevokedAt() != null) {
            refreshTokenRepository.revokeFamily(oldToken.getFamilyId(), now);
            throw new UnauthorizedException("You are logged out because of suspicious activity. Sign in again");
        }

        if (!oldToken.getExpiresAt().isAfter(now)) {
            refreshTokenRepository.revoke(oldToken.getRefreshTokenId(), now, null);
            throw new UnauthorizedException("Unauthorized, Sign in again");
        }

        String newRawToken = tokenCrypto.generateRandomToken();
        String newTokenHash = tokenCrypto.hashToken(newRawToken);

        Instant newExpiresAt = now.plus(refreshExpiration);

        UUID newTokenId = refreshTokenRepository.save(oldToken.getAppUserId(), newTokenHash, oldToken.getFamilyId(), newExpiresAt);
        refreshTokenRepository.revoke(oldToken.getRefreshTokenId(), now, newTokenId);

        String accessToken = jwtService.generateAccessToken(oldToken.getAppUserId().toString());

        return new RefreshResult(newRawToken, accessToken);
    }

    @Transactional
    public void revokeRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        String tokenHash = tokenCrypto.hashToken(rawToken);
        refreshTokenRepository.revokeByTokenHash(tokenHash);
    }
}
