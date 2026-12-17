package com.perfin.perfin_api.security.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
public class RefreshToken {
    private UUID refreshTokenId;
    private UUID appUserId;
    private String tokenHash;
    private UUID familyId;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant revokedAt;
    private UUID replacedBy;
}
