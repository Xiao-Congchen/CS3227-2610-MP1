package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class PeriodFilterTest {

    @Test
    void constructor_validPeriod_storesDates() {
        LocalDate startDate = LocalDate.of(2026, 9, 1);
        LocalDate endDate = LocalDate.of(2026, 9, 30);

        PeriodFilter periodFilter = new PeriodFilter(startDate, endDate);

        assertEquals(startDate, periodFilter.startDate());
        assertEquals(endDate, periodFilter.endDate());
    }

    @Test
    void constructor_sameStartAndEndDate_storesDates() {
        LocalDate date = LocalDate.of(2026, 9, 1);

        PeriodFilter periodFilter = new PeriodFilter(date, date);

        assertEquals(date, periodFilter.startDate());
        assertEquals(date, periodFilter.endDate());
    }

    @Test
    void constructor_startDateAfterEndDate_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> new PeriodFilter(
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 9, 30)));
    }

    @Test
    void constructor_nullInputs_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new PeriodFilter(null, LocalDate.of(2026, 9, 30)));
        assertThrows(NullPointerException.class, () -> new PeriodFilter(LocalDate.of(2026, 9, 1), null));
    }
}
