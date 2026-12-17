package com.perfin.perfin_api.exception_handler.dto;

import java.time.Instant;

public record ApiErrorResponse (
        Instant timestamp,
        int status,
        String error,
        String message,
        String path
) {}
