package com.sergeyadler.FinBuddy.dto;

import lombok.Getter;

import java.math.BigDecimal;

@Getter
public class BalanceResponse {
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal balance;

    public BalanceResponse(BigDecimal income, BigDecimal expense, BigDecimal balance) {
        this.income = income;
        this.expense = expense;
        this.balance = balance;
    }

}