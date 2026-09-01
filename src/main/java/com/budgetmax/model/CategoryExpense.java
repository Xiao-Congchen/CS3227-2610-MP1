package com.budgetmax.model;

import java.math.BigDecimal;
import java.util.Objects;

public record CategoryExpense<T extends Category>(T category, BigDecimal amount) {

    public CategoryExpense {
        Objects.requireNonNull(category, "Expense category cannot be null.");
        Objects.requireNonNull(amount, "Expense amount cannot be null.");
    }
}
