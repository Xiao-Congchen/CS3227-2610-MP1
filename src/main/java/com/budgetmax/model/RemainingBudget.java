package com.budgetmax.model;

import java.math.BigDecimal;
import java.util.Objects;

public record RemainingBudget(
        TransactionCategory category,
        BigDecimal limit,
        BigDecimal spent,
        BigDecimal remaining) {

    public RemainingBudget {
        Objects.requireNonNull(category, "Budget category cannot be null.");
        Objects.requireNonNull(limit, "Budget limit cannot be null.");
        Objects.requireNonNull(spent, "Budget spent amount cannot be null.");
        Objects.requireNonNull(remaining, "Remaining budget amount cannot be null.");
    }
}
