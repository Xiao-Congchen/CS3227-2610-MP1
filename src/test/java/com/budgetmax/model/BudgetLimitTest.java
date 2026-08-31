package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

public class BudgetLimitTest {

    @Test
    public void constructor_zeroMonthlyLimit_createsBudgetLimit() {
        Category category = new Category("Food", true);
        BudgetLimit budgetLimit = new BudgetLimit(category, BigDecimal.ZERO);

        assertEquals(category, budgetLimit.category());
        assertEquals(BigDecimal.ZERO, budgetLimit.monthlyLimit());
    }

    @Test
    public void constructor_positiveMonthlyLimit_createsBudgetLimit() {
        Category category = new Category("Transport", true);
        BigDecimal monthlyLimit = new BigDecimal("123.45");

        BudgetLimit budgetLimit = new BudgetLimit(category, monthlyLimit);

        assertEquals(category, budgetLimit.category());
        assertEquals(monthlyLimit, budgetLimit.monthlyLimit());
    }

    @Test
    public void constructor_negativeMonthlyLimit_exceptionThrown() {
        Category category = new Category("Utilities", true);

        assertThrows(IllegalArgumentException.class, () -> new BudgetLimit(category, new BigDecimal("-0.01")));
    }

    @Test
    public void constructor_nullCategory_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new BudgetLimit(null, BigDecimal.ZERO));
    }

    @Test
    public void constructor_nullMonthlyLimit_exceptionThrown() {
        Category category = new Category("Income", true);

        assertThrows(NullPointerException.class, () -> new BudgetLimit(category, null));
    }
}
