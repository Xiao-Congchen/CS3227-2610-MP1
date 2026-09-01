package com.budgetmax.model;

import java.util.Locale;
import java.util.Objects;

public abstract class Category {
    private final String name;
    private final boolean isPreset;

    protected Category(String name, boolean isPreset) {
        Objects.requireNonNull(name, "Category name cannot be null.");

        String normalizedName = normalizeName(name);
        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }

        this.name = normalizedName;
        this.isPreset = isPreset;
    }

    public String name() {
        return name;
    }

    public boolean isPreset() {
        return isPreset;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }

        Category category = (Category) other;
        return isPreset == category.isPreset && name.equals(category.name);
    }

    @Override
    public final int hashCode() {
        return Objects.hash(getClass(), name, isPreset);
    }

    @Override
    public final String toString() {
        return name;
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
