package com.budgetmax.model;

import java.math.BigDecimal;
import java.util.Objects;

public record BudgetLimit(TransactionCategory category, BigDecimal monthlyLimit) {

    public BudgetLimit {
        Objects.requireNonNull(category, "Budget transaction category cannot be null.");
        Objects.requireNonNull(monthlyLimit, "Monthly budget limit cannot be null.");

        if (monthlyLimit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Monthly budget limit cannot be negative.");
        }
    }
}
