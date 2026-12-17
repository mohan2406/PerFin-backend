package com.perfin.perfin_api.transaction.dto;

import java.time.LocalDate;
import java.util.Optional;

public record TransactionSummaryQueryRequest(
        Optional<LocalDate> from,

        Optional<LocalDate> to
) {}
