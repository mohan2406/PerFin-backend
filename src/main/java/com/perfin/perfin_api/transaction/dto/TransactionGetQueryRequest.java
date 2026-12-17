package com.perfin.perfin_api.transaction.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public record TransactionGetQueryRequest(

        Optional<LocalDate> from,

        Optional<LocalDate> to,

        Optional<UUID> typeId,

        Optional<UUID> categoryId,

        Optional<String> sortBy,

        Optional<String> direction,

        @NotNull
        @Min(1)
        Integer page,

        @NotNull
        @Min(1)
        @Max(100)
        Integer size
) {}