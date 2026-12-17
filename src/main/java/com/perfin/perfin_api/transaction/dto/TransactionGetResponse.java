package com.perfin.perfin_api.transaction.dto;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionGetResponse(
        UUID transactionId,
        BigDecimal amount,
        String description,
        LocalDate transactionDate,
        CategoryGetResponse category
) {}
