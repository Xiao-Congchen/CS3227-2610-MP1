package com.budgetmax.model;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public record Category(String name, boolean isPreset) {
    private static final List<Category> DEFAULT_PRESETS = List.of(
            new Category("Food", true),
            new Category("Transport", true),
            new Category("Utilities", true),
            new Category("Rent", true),
            new Category("Entertainment", true),
            new Category("Healthcare", true),
            new Category("Shopping", true),
            new Category("Income", true),
            new Category("Other", true));

    public Category {
        Objects.requireNonNull(name, "Category name cannot be null.");

        name = normalizeName(name);
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
    }

    public static List<Category> defaultPresets() {
        return DEFAULT_PRESETS;
    }

    private static String normalizeName(String rawName) {
        String trimmedName = rawName.trim();
        if (trimmedName.isEmpty()) {
            return trimmedName;
        }

        String firstLetter = trimmedName.substring(0, 1).toUpperCase(Locale.ROOT);
        String remainingLetters = trimmedName.substring(1).toLowerCase(Locale.ROOT);
        return firstLetter + remainingLetters;
    }
}
