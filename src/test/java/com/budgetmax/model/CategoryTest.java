package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

public class CategoryTest {

    @Test
    public void constructor_nameWithSurroundingSpaces_trimsAndCapitalizesName() {
        Category category = new Category("  food  ", false);

        assertEquals("Food", category.name());
        assertEquals(false, category.isPreset());
    }

    @Test
    public void constructor_mixedCaseName_normalizesToFirstLetterCapitalization() {
        Category category = new Category("tRANSPORT", true);

        assertEquals("Transport", category.name());
        assertEquals(true, category.isPreset());
    }

    @Test
    public void constructor_singleLetterName_capitalizesName() {
        Category category = new Category("f", false);

        assertEquals("F", category.name());
    }

    @Test
    public void constructor_emptyName_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> new Category("", false));
    }

    @Test
    public void constructor_whitespaceOnlyName_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> new Category("   ", false));
    }

    @Test
    public void constructor_nullName_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new Category(null, false));
    }

    @Test
    public void defaultPresets_starterCategories_returnsNormalizedPresetCategories() {
        List<String> presetNames = Category.defaultPresets().stream()
                .map(Category::name)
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
        Category.defaultPresets().forEach(category -> assertEquals(true, category.isPreset()));
    }

    @Test
    public void defaultPresets_returnedList_exceptionThrownWhenModified() {
        assertThrows(UnsupportedOperationException.class, () -> Category.defaultPresets()
                .add(new Category("Custom", false)));
    }
}
