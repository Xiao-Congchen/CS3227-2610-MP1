package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class TransactionTest {

    @Test
    void constructor_validFields_createsTransaction() {
        LocalDate date = LocalDate.of(2026, 9, 1);
        BigDecimal amount = new BigDecimal("12.50");
        TransactionCategory category = new TransactionCategory("Food", true);
        PaymentMethod paymentMethod = new PaymentMethod("Cash", true);

        Transaction transaction = new Transaction(
                date, amount, Direction.OUTFLOW, category, paymentMethod, "Lunch");

        assertNotNull(transaction.id());
        assertEquals(date, transaction.date());
        assertEquals(amount, transaction.amount());
        assertEquals(Direction.OUTFLOW, transaction.direction());
        assertEquals(category, transaction.transactionCategory());
        assertEquals(paymentMethod, transaction.paymentMethod());
        assertEquals("Lunch", transaction.description());
    }

    @Test
    void constructor_multipleTransactions_generatesDifferentIds() {
        Transaction firstTransaction = createTransactionWithDescription("First");
        Transaction secondTransaction = createTransactionWithDescription("Second");

        assertNotEquals(firstTransaction.id(), secondTransaction.id());
    }

    @Test
    void restore_existingId_preservesId() {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");

        Transaction transaction = Transaction.restore(
                id,
                LocalDate.of(2026, 9, 1),
                new BigDecimal("12.50"),
                Direction.OUTFLOW,
                new TransactionCategory("Food", true),
                new PaymentMethod("Cash", true),
                "Lunch");

        assertEquals(id, transaction.id());
    }

    @Test
    void constructor_customCategoryAndPaymentMethod_storesNormalizedValues() {
        Transaction transaction = new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("20.00"),
                Direction.OUTFLOW,
                new TransactionCategory("  groceries  ", false),
                new PaymentMethod("  paynow  ", false),
                "Groceries");

        assertEquals("Groceries", transaction.transactionCategory().name());
        assertEquals(false, transaction.transactionCategory().isPreset());
        assertEquals("Paynow", transaction.paymentMethod().name());
        assertEquals(false, transaction.paymentMethod().isPreset());
    }

    @Test
    void constructor_descriptionWithSurroundingSpaces_trimsDescription() {
        Transaction transaction = new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("15.00"),
                Direction.OUTFLOW,
                new TransactionCategory("Food", true),
                new PaymentMethod("Cash", true),
                "  Dinner  ");

        assertEquals("Dinner", transaction.description());
    }

    @Test
    void constructor_singleCharacterDescription_createsTransaction() {
        Transaction transaction = new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("1.00"),
                Direction.OUTFLOW,
                new TransactionCategory("Other", true),
                new PaymentMethod("Cash", true),
                "A");

        assertEquals("A", transaction.description());
    }

    @Test
    void constructor_smallestCentAmount_createsTransaction() {
        Transaction transaction = new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("0.01"),
                Direction.OUTFLOW,
                new TransactionCategory("Other", true),
                new PaymentMethod("Cash", true),
                "Small purchase");

        assertEquals(new BigDecimal("0.01"), transaction.amount());
    }

    @Test
    void constructor_zeroAmount_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> createTransactionWithAmount(BigDecimal.ZERO));
    }

    @Test
    void constructor_negativeAmount_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> createTransactionWithAmount(new BigDecimal("-0.01")));
    }

    @Test
    void constructor_nullDate_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new Transaction(
                null,
                new BigDecimal("1.00"),
                Direction.OUTFLOW,
                new TransactionCategory("Other", true),
                new PaymentMethod("Cash", true),
                "Description"));
    }

    @Test
    void constructor_nullAmount_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> createTransactionWithAmount(null));
    }

    @Test
    void constructor_nullDirection_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("1.00"),
                null,
                new TransactionCategory("Other", true),
                new PaymentMethod("Cash", true),
                "Description"));
    }

    @Test
    void constructor_nullTransactionCategory_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("1.00"),
                Direction.OUTFLOW,
                null,
                new PaymentMethod("Cash", true),
                "Description"));
    }

    @Test
    void constructor_nullPaymentMethod_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("1.00"),
                Direction.OUTFLOW,
                new TransactionCategory("Other", true),
                null,
                "Description"));
    }

    @Test
    void constructor_nullDescription_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("1.00"),
                Direction.OUTFLOW,
                new TransactionCategory("Other", true),
                new PaymentMethod("Cash", true),
                null));
    }

    @Test
    void constructor_emptyDescription_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> createTransactionWithDescription(""));
    }

    @Test
    void constructor_whitespaceOnlyDescription_exceptionThrown() {
        assertThrows(IllegalArgumentException.class, () -> createTransactionWithDescription("   "));
    }

    private Transaction createTransactionWithAmount(BigDecimal amount) {
        return new Transaction(
                LocalDate.of(2026, 9, 1),
                amount,
                Direction.OUTFLOW,
                new TransactionCategory("Other", true),
                new PaymentMethod("Cash", true),
                "Description");
    }

    private Transaction createTransactionWithDescription(String description) {
        return new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("1.00"),
                Direction.OUTFLOW,
                new TransactionCategory("Other", true),
                new PaymentMethod("Cash", true),
                description);
    }
}
