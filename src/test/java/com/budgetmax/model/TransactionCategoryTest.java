package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

public class TransactionCategoryTest {

    @Test
    public void constructor_nameWithSurroundingSpaces_trimsAndCapitalizesName() {
        TransactionCategory category = new TransactionCategory("  food  ", false);

        assertEquals("Food", category.name());
        assertEquals(false, category.isPreset());
        assertTrue(category instanceof Category);
    }

    @Test
    public void constructor_mixedCaseName_normalizesToFirstLetterCapitalization() {
        TransactionCategory category = new TransactionCategory("tRANSPORT", true);

        assertEquals("Transport", category.name());
        assertEquals(true, category.isPreset());
    }

    @Test
    public void constructor_singleLetterName_capitalizesName() {
        TransactionCategory category = new TransactionCategory("f", false);

        assertEquals("F", category.name());
    }

    @Test
    public void constructor_emptyName_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> new TransactionCategory("", false));
    }

    @Test
    public void constructor_whitespaceOnlyName_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> new TransactionCategory("   ", false));
    }

    @Test
    public void constructor_nullName_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new TransactionCategory(null, false));
    }

    @Test
    public void defaultPresets_starterCategories_returnsNormalizedPresetCategories() {
        List<String> presetNames = TransactionCategory.defaultPresets().stream()
                .map(TransactionCategory::name)
                .toList();

        assertIterableEquals(List.of(
                "Food",
                "Transport",
                "Utilities",
                "Rent",
                "Entertainment",
                "Healthcare",
                "Shopping",
                "Income",
                "Other"), presetNames);
        TransactionCategory.defaultPresets().forEach(category -> assertEquals(true, category.isPreset()));
    }

    @Test
    public void defaultPresets_returnedList_exceptionThrownWhenModified() {
        assertThrows(UnsupportedOperationException.class, () -> TransactionCategory.defaultPresets()
                .add(new TransactionCategory("Custom", false)));
    }
}
