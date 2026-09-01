package com.budgetmax.model;

import java.util.List;

public class TransactionCategory extends Category {
    private static final List<TransactionCategory> DEFAULT_PRESETS = List.of(
            new TransactionCategory("Food", true),
            new TransactionCategory("Transport", true),
            new TransactionCategory("Utilities", true),
            new TransactionCategory("Rent", true),
            new TransactionCategory("Entertainment", true),
            new TransactionCategory("Healthcare", true),
            new TransactionCategory("Shopping", true),
            new TransactionCategory("Income", true),
            new TransactionCategory("Other", true));

    public TransactionCategory(String name, boolean isPreset) {
        super(name, isPreset);
    }

    public static List<TransactionCategory> defaultPresets() {
        return DEFAULT_PRESETS;
    }
}
