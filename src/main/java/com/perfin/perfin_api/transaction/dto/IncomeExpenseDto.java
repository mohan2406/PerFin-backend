package com.perfin.perfin_api.transaction.dto;

import java.math.BigDecimal;

public record IncomeExpenseDto(
        BigDecimal income,
        BigDecimal expense
) {}
