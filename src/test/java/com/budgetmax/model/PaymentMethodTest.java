package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PaymentMethodTest {

    @Test
    void constructor_nameWithSurroundingSpaces_trimsAndCapitalizesName() {
        PaymentMethod paymentMethod = new PaymentMethod("  cash  ", false);

        assertEquals("Cash", paymentMethod.name());
        assertEquals(false, paymentMethod.isPreset());
        assertTrue(paymentMethod instanceof Category);
    }

    @Test
    void constructor_mixedCaseName_normalizesToFirstLetterCapitalization() {
        PaymentMethod paymentMethod = new PaymentMethod("cREDIT CARD", true);

        assertEquals("Credit card", paymentMethod.name());
        assertEquals(true, paymentMethod.isPreset());
    }

    @Test
    void constructor_singleLetterName_capitalizesName() {
        PaymentMethod paymentMethod = new PaymentMethod("c", false);

        assertEquals("C", paymentMethod.name());
    }

    @Test
    void constructor_emptyName_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> new PaymentMethod("", false));
    }

    @Test
    void constructor_whitespaceOnlyName_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> new PaymentMethod("   ", false));
    }

    @Test
    void constructor_nullName_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new PaymentMethod(null, false));
    }

    @Test
    void defaultPresets_starterMethods_returnsNormalizedPresetMethods() {
        List<String> presetNames = PaymentMethod.defaultPresets().stream()
                .map(PaymentMethod::name)
                .toList();

        assertIterableEquals(List.of(
                "Cash",
                "Credit card",
                "Debit card",
                "Bank transfer",
                "Other"), presetNames);
        PaymentMethod.defaultPresets().forEach(paymentMethod -> assertEquals(true, paymentMethod.isPreset()));
    }

    @Test
    void defaultPresets_returnedList_exceptionThrownWhenModified() {
        assertThrows(UnsupportedOperationException.class, () -> PaymentMethod.defaultPresets()
                .add(new PaymentMethod("Paynow", false)));
    }
}
