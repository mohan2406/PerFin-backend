package com.perfin.perfin_api.transaction.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ExpenseCategorySummary(
        UUID categoryId,
        String categoryName,
        BigDecimal amount,
        BigDecimal percentage
) {}
