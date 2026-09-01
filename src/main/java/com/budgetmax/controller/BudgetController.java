package com.budgetmax.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import com.budgetmax.model.BudgetAnalytics;
import com.budgetmax.model.BudgetLimit;
import com.budgetmax.model.CategoryExpense;
import com.budgetmax.model.PaymentMethod;
import com.budgetmax.model.PeriodFilter;
import com.budgetmax.model.RemainingBudget;
import com.budgetmax.model.Transaction;
import com.budgetmax.model.TransactionCategory;
import com.budgetmax.storage.BudgetLimitStorage;
import com.budgetmax.storage.TransactionStorage;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class BudgetController {
    private final TransactionStorage transactionStorage;
    private final BudgetLimitStorage budgetLimitStorage;
    private final ObservableList<Transaction> transactions;
    private final ObservableList<BudgetLimit> budgetLimits;
    private final ObservableList<TransactionCategory> transactionCategories;
    private final ObservableList<PaymentMethod> paymentMethods;
    private final ObservableList<Transaction> readonlyTransactions;
    private final ObservableList<BudgetLimit> readonlyBudgetLimits;
    private final ObservableList<TransactionCategory> readonlyTransactionCategories;
    private final ObservableList<PaymentMethod> readonlyPaymentMethods;

    public BudgetController(TransactionStorage transactionStorage, BudgetLimitStorage budgetLimitStorage) {
        this.transactionStorage = Objects.requireNonNull(transactionStorage, "Transaction storage cannot be null.");
        this.budgetLimitStorage = Objects.requireNonNull(budgetLimitStorage, "Budget limit storage cannot be null.");
        this.transactions = FXCollections.observableArrayList();
        this.budgetLimits = FXCollections.observableArrayList();
        this.transactionCategories = FXCollections.observableArrayList(TransactionCategory.defaultPresets());
        this.paymentMethods = FXCollections.observableArrayList(PaymentMethod.defaultPresets());
        this.readonlyTransactions = FXCollections.unmodifiableObservableList(transactions);
        this.readonlyBudgetLimits = FXCollections.unmodifiableObservableList(budgetLimits);
        this.readonlyTransactionCategories = FXCollections.unmodifiableObservableList(transactionCategories);
        this.readonlyPaymentMethods = FXCollections.unmodifiableObservableList(paymentMethods);
    }

    public static BudgetController defaultController() {
        return new BudgetController(TransactionStorage.defaultStorage(), BudgetLimitStorage.defaultStorage());
    }

    public ObservableList<Transaction> getTransactions() {
        return readonlyTransactions;
    }

    public List<Transaction> queryTransactions(PeriodFilter periodFilter) {
        return BudgetAnalytics.transactionsInPeriod(transactions, periodFilter);
    }

    public ObservableList<BudgetLimit> getBudgetLimits() {
        return readonlyBudgetLimits;
    }

    public ObservableList<TransactionCategory> getTransactionCategories() {
        return readonlyTransactionCategories;
    }

    public ObservableList<PaymentMethod> getPaymentMethods() {
        return readonlyPaymentMethods;
    }

    public void addTransaction(Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction cannot be null.");

        transactions.add(transaction);
        trackTransactionCategories(transaction);
    }

    public void updateTransaction(Transaction oldTransaction, Transaction newTransaction) {
        Objects.requireNonNull(oldTransaction, "Old transaction cannot be null.");
        Objects.requireNonNull(newTransaction, "New transaction cannot be null.");

        int transactionIndex = transactions.indexOf(oldTransaction);
        if (transactionIndex < 0) {
            throw new IllegalArgumentException("Transaction to update was not found.");
        }

        Transaction updatedTransaction = Transaction.restore(
                oldTransaction.id(),
                newTransaction.date(),
                newTransaction.amount(),
                newTransaction.direction(),
                newTransaction.transactionCategory(),
                newTransaction.paymentMethod(),
                newTransaction.description());
        transactions.set(transactionIndex, updatedTransaction);
        trackTransactionCategories(updatedTransaction);
    }

    public void deleteTransaction(Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction cannot be null.");

        transactions.remove(transaction);
    }

    public void setBudgetLimit(BudgetLimit budgetLimit) {
        Objects.requireNonNull(budgetLimit, "Budget limit cannot be null.");

        int existingLimitIndex = findBudgetLimitIndex(budgetLimit.category());
        if (existingLimitIndex >= 0) {
            budgetLimits.set(existingLimitIndex, budgetLimit);
        } else {
            budgetLimits.add(budgetLimit);
        }
        addTransactionCategoryIfMissing(budgetLimit.category());
    }

    public void removeBudgetLimit(TransactionCategory category) {
        Objects.requireNonNull(category, "Transaction category cannot be null.");

        int existingLimitIndex = findBudgetLimitIndex(category);
        if (existingLimitIndex >= 0) {
            budgetLimits.remove(existingLimitIndex);
        }
    }

    public void load() throws IOException {
        List<Transaction> loadedTransactions = transactionStorage.loadTransactions();
        List<BudgetLimit> loadedBudgetLimits = budgetLimitStorage.loadBudgetLimits();

        transactions.setAll(loadedTransactions);
        budgetLimits.setAll(loadedBudgetLimits);
        resetKnownCategories();
        for (Transaction transaction : loadedTransactions) {
            trackTransactionCategories(transaction);
        }
        for (BudgetLimit budgetLimit : loadedBudgetLimits) {
            addTransactionCategoryIfMissing(budgetLimit.category());
        }
    }

    public void saveOnClose() throws IOException {
        transactionStorage.saveTransactions(transactions);
        budgetLimitStorage.saveBudgetLimits(budgetLimits);
    }

    public BigDecimal getTotalExpenses(TransactionCategory category, PeriodFilter periodFilter) {
        return BudgetAnalytics.totalExpenses(transactions, category, periodFilter);
    }

    public BigDecimal getTotalIncome(TransactionCategory category, PeriodFilter periodFilter) {
        return BudgetAnalytics.totalIncome(transactions, category, periodFilter);
    }

    public List<CategoryExpense<TransactionCategory>> getExpensesByTransactionCategory(
            TransactionCategory category, PeriodFilter periodFilter) {
        return BudgetAnalytics.expensesByTransactionCategory(transactions, category, periodFilter);
    }

    public List<CategoryExpense<PaymentMethod>> getExpensesByPaymentMethod(
            PaymentMethod paymentMethod, PeriodFilter periodFilter) {
        return BudgetAnalytics.expensesByPaymentMethod(transactions, paymentMethod, periodFilter);
    }

    public List<RemainingBudget> getRemainingBudgets(TransactionCategory category, PeriodFilter periodFilter) {
        return BudgetAnalytics.remainingBudgets(transactions, budgetLimits, category, periodFilter);
    }

    private int findBudgetLimitIndex(TransactionCategory category) {
        for (int i = 0; i < budgetLimits.size(); i++) {
            if (hasSameName(budgetLimits.get(i).category(), category)) {
                return i;
            }
        }
        return -1;
    }

    private void trackTransactionCategories(Transaction transaction) {
        addTransactionCategoryIfMissing(transaction.transactionCategory());
        addPaymentMethodIfMissing(transaction.paymentMethod());
    }

    private void resetKnownCategories() {
        transactionCategories.setAll(TransactionCategory.defaultPresets());
        paymentMethods.setAll(PaymentMethod.defaultPresets());
    }

    private void addTransactionCategoryIfMissing(TransactionCategory category) {
        if (transactionCategories.stream().noneMatch(existingCategory -> hasSameName(existingCategory, category))) {
            transactionCategories.add(category);
        }
    }

    private void addPaymentMethodIfMissing(PaymentMethod paymentMethod) {
        if (paymentMethods.stream().noneMatch(existingMethod -> hasSameName(existingMethod, paymentMethod))) {
            paymentMethods.add(paymentMethod);
        }
    }

    private boolean hasSameName(TransactionCategory firstCategory, TransactionCategory secondCategory) {
        return firstCategory.name().equals(secondCategory.name());
    }

    private boolean hasSameName(PaymentMethod firstPaymentMethod, PaymentMethod secondPaymentMethod) {
        return firstPaymentMethod.name().equals(secondPaymentMethod.name());
    }
}
