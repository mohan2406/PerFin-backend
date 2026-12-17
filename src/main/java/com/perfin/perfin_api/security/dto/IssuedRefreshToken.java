package com.perfin.perfin_api.security.dto;

import java.time.Instant;

public record IssuedRefreshToken (
        String rawToken,
        Instant expiresAt
) {}
