package com.budgetmax.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class BudgetAnalytics {

    private BudgetAnalytics() {
    }

    public static BigDecimal totalExpenses(List<Transaction> transactions) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        return transactions.stream()
                .filter(transaction -> transaction.direction() == Direction.OUTFLOW)
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static List<CategoryExpense<TransactionCategory>> expensesByTransactionCategory(
            List<Transaction> transactions) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        Map<TransactionCategory, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction transaction : transactions) {
            if (transaction.direction() == Direction.OUTFLOW) {
                totals.merge(transaction.transactionCategory(), transaction.amount(), BigDecimal::add);
            }
        }

        List<CategoryExpense<TransactionCategory>> expenses = new ArrayList<>();
        totals.forEach((category, amount) -> expenses.add(new CategoryExpense<>(category, amount)));
        return expenses;
    }

    public static List<CategoryExpense<TransactionCategory>> expensesByTransactionCategory(
            List<Transaction> transactions, TransactionCategory category) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");
        Objects.requireNonNull(category, "Transaction category cannot be null.");

        BigDecimal total = transactions.stream()
                .filter(transaction -> transaction.direction() == Direction.OUTFLOW)
                .filter(transaction -> transaction.transactionCategory().equals(category))
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return List.of(new CategoryExpense<>(category, total));
    }

    public static List<CategoryExpense<PaymentMethod>> expensesByPaymentMethod(List<Transaction> transactions) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        Map<PaymentMethod, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction transaction : transactions) {
            if (transaction.direction() == Direction.OUTFLOW) {
                totals.merge(transaction.paymentMethod(), transaction.amount(), BigDecimal::add);
            }
        }

        List<CategoryExpense<PaymentMethod>> expenses = new ArrayList<>();
        totals.forEach((paymentMethod, amount) -> expenses.add(new CategoryExpense<>(paymentMethod, amount)));
        return expenses;
    }

    public static List<CategoryExpense<PaymentMethod>> expensesByPaymentMethod(
            List<Transaction> transactions, PaymentMethod paymentMethod) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");
        Objects.requireNonNull(paymentMethod, "Payment method cannot be null.");

        BigDecimal total = transactions.stream()
                .filter(transaction -> transaction.direction() == Direction.OUTFLOW)
                .filter(transaction -> transaction.paymentMethod().equals(paymentMethod))
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return List.of(new CategoryExpense<>(paymentMethod, total));
    }

    public static List<RemainingBudget> remainingBudgets(
            List<Transaction> transactions, List<BudgetLimit> budgetLimits) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");
        Objects.requireNonNull(budgetLimits, "Budget limits cannot be null.");

        List<RemainingBudget> remainingBudgets = new ArrayList<>();
        for (BudgetLimit budgetLimit : budgetLimits) {
            remainingBudgets.add(toRemainingBudget(transactions, budgetLimit));
        }
        return remainingBudgets;
    }

    public static List<RemainingBudget> remainingBudget(List<Transaction> transactions, BudgetLimit budgetLimit) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");
        Objects.requireNonNull(budgetLimit, "Budget limit cannot be null.");

        return List.of(toRemainingBudget(transactions, budgetLimit));
    }

    private static RemainingBudget toRemainingBudget(List<Transaction> transactions, BudgetLimit budgetLimit) {
        BigDecimal spent = expensesByTransactionCategory(transactions, budgetLimit.category()).get(0).amount();
        return new RemainingBudget(
                budgetLimit.category(),
                budgetLimit.monthlyLimit(),
                spent,
                budgetLimit.monthlyLimit().subtract(spent));
    }
}
