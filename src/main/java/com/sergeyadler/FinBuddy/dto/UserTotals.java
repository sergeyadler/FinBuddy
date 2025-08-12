package com.sergeyadler.FinBuddy.dto;

import java.math.BigDecimal;

public interface UserTotals {
    BigDecimal getTotalIncome();
    BigDecimal getTotalExpense();
}
