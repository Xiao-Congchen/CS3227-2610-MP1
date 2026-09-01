package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DirectionTest {

    @Test
    void values_allDirectionsInDeclarationOrder_containsInflowAndOutflow() {
        assertEquals(Direction.INFLOW, Direction.values()[0]);
        assertEquals(Direction.OUTFLOW, Direction.values()[1]);
        assertEquals(2, Direction.values().length);
    }

    @Test
    void valueOf_validSerializedNames_returnsMatchingDirection() {
        assertEquals(Direction.INFLOW, Direction.valueOf("INFLOW"));
        assertEquals(Direction.OUTFLOW, Direction.valueOf("OUTFLOW"));
    }

    @Test
    void valueOf_lowercaseName_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> Direction.valueOf("inflow"));
    }
}
