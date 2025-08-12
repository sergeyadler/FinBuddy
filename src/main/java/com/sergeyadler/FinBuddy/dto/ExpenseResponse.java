package com.sergeyadler.FinBuddy.dto;

import com.sergeyadler.FinBuddy.model.Expense.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseResponse(
        Long id,
        BigDecimal amount,
        String category,
        String note,
        LocalDate date,
        TransactionType type
) {}
