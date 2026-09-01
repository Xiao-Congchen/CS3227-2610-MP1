package com.budgetmax.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public final class Transaction {
    private final UUID id;
    private final LocalDate date;
    private final BigDecimal amount;
    private final Direction direction;
    private final TransactionCategory transactionCategory;
    private final PaymentMethod paymentMethod;
    private final String description;

    public Transaction(
            LocalDate date,
            BigDecimal amount,
            Direction direction,
            TransactionCategory transactionCategory,
            PaymentMethod paymentMethod,
            String description) {
        this(UUID.randomUUID(), date, amount, direction, transactionCategory, paymentMethod, description);
    }

    private Transaction(
            UUID id,
            LocalDate date,
            BigDecimal amount,
            Direction direction,
            TransactionCategory transactionCategory,
            PaymentMethod paymentMethod,
            String description) {
        this.id = Objects.requireNonNull(id, "Transaction id cannot be null.");
        this.date = Objects.requireNonNull(date, "Transaction date cannot be null.");
        this.amount = Objects.requireNonNull(amount, "Transaction amount cannot be null.");
        this.direction = Objects.requireNonNull(direction, "Transaction direction cannot be null.");
        this.transactionCategory = Objects.requireNonNull(transactionCategory, "Transaction category cannot be null.");
        this.paymentMethod = Objects.requireNonNull(paymentMethod, "Payment method cannot be null.");
        this.description = normalizeDescription(description);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transaction amount must be positive.");
        }
    }

    public static Transaction restore(
            UUID id,
            LocalDate date,
            BigDecimal amount,
            Direction direction,
            TransactionCategory transactionCategory,
            PaymentMethod paymentMethod,
            String description) {
        return new Transaction(id, date, amount, direction, transactionCategory, paymentMethod, description);
    }

    public UUID id() {
        return id;
    }

    public LocalDate date() {
        return date;
    }

    public BigDecimal amount() {
        return amount;
    }

    public Direction direction() {
        return direction;
    }

    public TransactionCategory transactionCategory() {
        return transactionCategory;
    }

    public PaymentMethod paymentMethod() {
        return paymentMethod;
    }

    public String description() {
        return description;
    }

    private static String normalizeDescription(String description) {
        Objects.requireNonNull(description, "Transaction description cannot be null.");

        String normalizedDescription = description.trim();
        if (normalizedDescription.isEmpty()) {
            throw new IllegalArgumentException("Transaction description cannot be empty.");
        }
        return normalizedDescription;
    }
}
