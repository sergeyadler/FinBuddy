package com.sergeyadler.FinBuddy.dto;

import com.sergeyadler.FinBuddy.model.Expense.TransactionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(
        @NotNull @Positive BigDecimal amount,
        @NotNull String category,
        String note,
        @NotNull LocalDate date,
        @NotNull TransactionType type
) {}
