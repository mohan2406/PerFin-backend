package com.perfin.perfin_api.security.dto;

import java.time.Instant;
import java.util.UUID;

public record RefreshResult(
   String newRawToken,
   String accessToken
) {}
