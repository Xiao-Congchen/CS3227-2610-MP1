package com.budgetmax.model;

import java.util.List;

public class PaymentMethod extends Category {
    private static final List<PaymentMethod> DEFAULT_PRESETS = List.of(
            new PaymentMethod("Cash", true),
            new PaymentMethod("Credit card", true),
            new PaymentMethod("Debit card", true),
            new PaymentMethod("Bank transfer", true),
            new PaymentMethod("Other", true));

    public PaymentMethod(String name, boolean isPreset) {
        super(name, isPreset);
    }

    public static List<PaymentMethod> defaultPresets() {
        return DEFAULT_PRESETS;
    }
}
