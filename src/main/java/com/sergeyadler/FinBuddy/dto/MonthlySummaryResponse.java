package com.sergeyadler.FinBuddy.dto;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

public record MonthlySummaryResponse(
        YearMonth month,
        BigDecimal incomeTotal,
        BigDecimal expenseTotal,
        BigDecimal balance,
        Map<String, BigDecimal> topCategories // category -> сумма (топ-3, например)
) {}
