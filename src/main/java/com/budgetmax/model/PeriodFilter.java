package com.budgetmax.model;

import java.time.LocalDate;
import java.util.Objects;

public record PeriodFilter(LocalDate startDate, LocalDate endDate) {

    public PeriodFilter {
        Objects.requireNonNull(startDate, "Start date cannot be null.");
        Objects.requireNonNull(endDate, "End date cannot be null.");

        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }
    }
}
