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

    public static BigDecimal totalExpenses(
            List<Transaction> transactions, TransactionCategory category, PeriodFilter periodFilter) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        return totalByDirection(transactions, Direction.OUTFLOW, category, periodFilter);
    }

    public static BigDecimal totalIncome(
            List<Transaction> transactions, TransactionCategory category, PeriodFilter periodFilter) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        return totalByDirection(transactions, Direction.INFLOW, category, periodFilter);
    }

    private static BigDecimal totalByDirection(
            List<Transaction> transactions, Direction direction, TransactionCategory category,
            PeriodFilter periodFilter) {
        return filterTransactions(transactions, periodFilter).stream()
                .filter(transaction -> transaction.direction() == direction)
                .filter(transaction -> category == null || hasSameName(transaction.transactionCategory(), category))
                .map(Transaction::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static List<Transaction> transactionsInPeriod(List<Transaction> transactions, PeriodFilter periodFilter) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        return filterTransactions(transactions, periodFilter);
    }

    public static List<CategoryExpense<TransactionCategory>> expensesByTransactionCategory(
            List<Transaction> transactions, TransactionCategory category, PeriodFilter periodFilter) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        if (category != null) {
            return List.of(new CategoryExpense<>(
                    category, totalExpenses(transactions, category, periodFilter)));
        }

        Map<TransactionCategory, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction transaction : filterTransactions(transactions, periodFilter)) {
            if (transaction.direction() == Direction.OUTFLOW) {
                mergeByTransactionCategory(totals, transaction.transactionCategory(), transaction.amount());
            }
        }

        List<CategoryExpense<TransactionCategory>> expenses = new ArrayList<>();
        totals.forEach((groupedCategory, amount) -> expenses.add(new CategoryExpense<>(groupedCategory, amount)));
        return expenses;
    }

    public static List<CategoryExpense<PaymentMethod>> expensesByPaymentMethod(
            List<Transaction> transactions, PaymentMethod paymentMethod, PeriodFilter periodFilter) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        if (paymentMethod != null) {
            BigDecimal total = filterTransactions(transactions, periodFilter).stream()
                    .filter(transaction -> transaction.direction() == Direction.OUTFLOW)
                    .filter(transaction -> hasSameName(transaction.paymentMethod(), paymentMethod))
                    .map(Transaction::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return List.of(new CategoryExpense<>(paymentMethod, total));
        }

        Map<PaymentMethod, BigDecimal> totals = new LinkedHashMap<>();
        for (Transaction transaction : filterTransactions(transactions, periodFilter)) {
            if (transaction.direction() == Direction.OUTFLOW) {
                mergeByPaymentMethod(totals, transaction.paymentMethod(), transaction.amount());
            }
        }

        List<CategoryExpense<PaymentMethod>> expenses = new ArrayList<>();
        totals.forEach((groupedPaymentMethod, amount) -> expenses.add(
                new CategoryExpense<>(groupedPaymentMethod, amount)));
        return expenses;
    }

    public static List<RemainingBudget> remainingBudgets(
            List<Transaction> transactions,
            List<BudgetLimit> budgetLimits,
            TransactionCategory category,
            PeriodFilter periodFilter) {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");
        Objects.requireNonNull(budgetLimits, "Budget limits cannot be null.");

        List<RemainingBudget> remainingBudgets = new ArrayList<>();
        for (BudgetLimit budgetLimit : budgetLimits) {
            if (category == null || hasSameName(budgetLimit.category(), category)) {
                remainingBudgets.add(toRemainingBudget(transactions, budgetLimit, periodFilter));
            }
        }
        return remainingBudgets;
    }

    private static List<Transaction> filterTransactions(List<Transaction> transactions, PeriodFilter periodFilter) {
        if (periodFilter == null) {
            return List.copyOf(transactions);
        }

        return transactions.stream()
                .filter(transaction -> !transaction.date().isBefore(periodFilter.startDate()))
                .filter(transaction -> !transaction.date().isAfter(periodFilter.endDate()))
                .toList();
    }

    private static RemainingBudget toRemainingBudget(
            List<Transaction> transactions, BudgetLimit budgetLimit, PeriodFilter periodFilter) {
        BigDecimal spent = totalExpenses(transactions, budgetLimit.category(), periodFilter);
        return new RemainingBudget(
                budgetLimit.category(),
                budgetLimit.monthlyLimit(),
                spent,
                budgetLimit.monthlyLimit().subtract(spent));
    }

    private static void mergeByTransactionCategory(
            Map<TransactionCategory, BigDecimal> totals, TransactionCategory category, BigDecimal amount) {
        for (TransactionCategory existingCategory : totals.keySet()) {
            if (hasSameName(existingCategory, category)) {
                totals.merge(existingCategory, amount, BigDecimal::add);
                return;
            }
        }
        totals.put(category, amount);
    }

    private static void mergeByPaymentMethod(
            Map<PaymentMethod, BigDecimal> totals, PaymentMethod paymentMethod, BigDecimal amount) {
        for (PaymentMethod existingPaymentMethod : totals.keySet()) {
            if (hasSameName(existingPaymentMethod, paymentMethod)) {
                totals.merge(existingPaymentMethod, amount, BigDecimal::add);
                return;
            }
        }
        totals.put(paymentMethod, amount);
    }

    private static boolean hasSameName(TransactionCategory firstCategory, TransactionCategory secondCategory) {
        return firstCategory.name().equals(secondCategory.name());
    }

    private static boolean hasSameName(PaymentMethod firstPaymentMethod, PaymentMethod secondPaymentMethod) {
        return firstPaymentMethod.name().equals(secondPaymentMethod.name());
    }
}
