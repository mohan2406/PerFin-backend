package com.perfin.perfin_api.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TokenCrypto")
class TokenCryptoTest {

    private final TokenCrypto tokenCrypto = new TokenCrypto();

    @Test
    @DisplayName("should generate URL-safe Base64 random tokens without padding")
    void should_generateUrlSafeRandomTokens_when_called() {
        String token1 = tokenCrypto.generateRandomToken();
        String token2 = tokenCrypto.generateRandomToken();

        assertThat(token1)
                .isNotBlank()
                .hasSize(43)
                .matches("^[A-Za-z0-9_-]+$");
        assertThat(token2)
                .isNotBlank()
                .hasSize(43)
                .isNotEqualTo(token1);
    }

    @Test
    @DisplayName("should produce deterministic SHA-256 URL-safe Base64 hashes")
    void should_produceDeterministicHash_when_hashingTokens() {
        String rawToken = "sample-refresh-token";

        String hash1 = tokenCrypto.hashToken(rawToken);
        String hash2 = tokenCrypto.hashToken(rawToken);
        String differentHash = tokenCrypto.hashToken("another-refresh-token");

        assertThat(hash1)
                .isNotBlank()
                .hasSize(43)
                .matches("^[A-Za-z0-9_-]+$")
                .isEqualTo(hash2)
                .isNotEqualTo(rawToken)
                .isNotEqualTo(differentHash);
    }
}
