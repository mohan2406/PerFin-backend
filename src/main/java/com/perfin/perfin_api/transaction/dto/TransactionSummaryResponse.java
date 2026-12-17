package com.perfin.perfin_api.transaction.dto;

import java.math.BigDecimal;
import java.util.List;

public record TransactionSummaryResponse(
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance,
        List<ExpenseCategorySummary> expenseBreakdown
) {}
