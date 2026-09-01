package com.budgetmax.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class BudgetAnalyticsTest {
    private static final LocalDate DEFAULT_DATE = LocalDate.of(2026, 9, 1);
    private static final TransactionCategory FOOD = new TransactionCategory("Food", true);
    private static final TransactionCategory TRANSPORT = new TransactionCategory("Transport", true);
    private static final TransactionCategory UTILITIES = new TransactionCategory("Utilities", true);
    private static final PaymentMethod CASH = new PaymentMethod("Cash", true);
    private static final PaymentMethod CARD = new PaymentMethod("Credit card", true);
    private static final PaymentMethod BANK_TRANSFER = new PaymentMethod("Bank transfer", true);

    @Test
    void totalExpenses_emptyTransactions_returnsZero() {
        assertEquals(BigDecimal.ZERO, BudgetAnalytics.totalExpenses(List.of(), null, null));
    }

    @Test
    void totalExpenses_onlyInflows_returnsZero() {
        List<Transaction> transactions = List.of(
                transaction("100.00", Direction.INFLOW, FOOD, CASH));

        assertEquals(BigDecimal.ZERO, BudgetAnalytics.totalExpenses(transactions, null, null));
    }

    @Test
    void totalExpenses_mixedDirections_sumsOnlyOutflows() {
        List<Transaction> transactions = List.of(
                transaction("10.50", Direction.OUTFLOW, FOOD, CASH),
                transaction("100.00", Direction.INFLOW, FOOD, CASH),
                transaction("2.25", Direction.OUTFLOW, TRANSPORT, CARD));

        assertEquals(new BigDecimal("12.75"), BudgetAnalytics.totalExpenses(transactions, null, null));
    }

    @Test
    void totalExpenses_withPeriod_sumsOnlyOutflowsWithinInclusivePeriod() {
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        List<Transaction> transactions = List.of(
                transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW, TRANSPORT, CARD),
                transaction(LocalDate.of(2026, 9, 30), "2.25", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 10, 1), "100.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 10), "1000.00", Direction.INFLOW, FOOD, CASH));

        assertEquals(new BigDecimal("17.75"), BudgetAnalytics.totalExpenses(transactions, null, september));
    }

    @Test
    void totalExpenses_nullTransactions_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> BudgetAnalytics.totalExpenses(null, null, null));
    }

    @Test
    void expensesByTransactionCategory_allCategories_groupsOutflowsByCategory() {
        List<Transaction> transactions = List.of(
                transaction("10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction("100.00", Direction.INFLOW, FOOD, CASH),
                transaction("5.50", Direction.OUTFLOW, TRANSPORT, CARD),
                transaction("2.25", Direction.OUTFLOW, FOOD, CARD));

        List<CategoryExpense<TransactionCategory>> expenses =
                BudgetAnalytics.expensesByTransactionCategory(transactions, null, null);

        assertEquals(List.of(
                new CategoryExpense<>(FOOD, new BigDecimal("12.25")),
                new CategoryExpense<>(TRANSPORT, new BigDecimal("5.50"))), expenses);
    }

    @Test
    void expensesByTransactionCategory_specificCategory_returnsOneItemList() {
        List<Transaction> transactions = List.of(
                transaction("10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction("5.50", Direction.OUTFLOW, TRANSPORT, CARD));

        List<CategoryExpense<TransactionCategory>> expenses =
                BudgetAnalytics.expensesByTransactionCategory(transactions, FOOD, null);

        assertEquals(List.of(new CategoryExpense<>(FOOD, new BigDecimal("10.00"))), expenses);
    }

    @Test
    void expensesByTransactionCategory_periodOnly_groupsOutflowsWithinPeriod() {
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        List<Transaction> transactions = List.of(
                transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW, TRANSPORT, CARD),
                transaction(LocalDate.of(2026, 9, 30), "2.25", Direction.OUTFLOW, FOOD, CARD));

        List<CategoryExpense<TransactionCategory>> expenses =
                BudgetAnalytics.expensesByTransactionCategory(transactions, null, september);

        assertEquals(List.of(
                new CategoryExpense<>(FOOD, new BigDecimal("12.25")),
                new CategoryExpense<>(TRANSPORT, new BigDecimal("5.50"))), expenses);
    }

    @Test
    void expensesByTransactionCategory_categoryAndPeriod_returnsStrictestOneItemList() {
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        List<Transaction> transactions = List.of(
                transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW, TRANSPORT, CARD),
                transaction(LocalDate.of(2026, 9, 30), "2.25", Direction.OUTFLOW, FOOD, CARD));

        List<CategoryExpense<TransactionCategory>> expenses =
                BudgetAnalytics.expensesByTransactionCategory(transactions, FOOD, september);

        assertEquals(List.of(new CategoryExpense<>(FOOD, new BigDecimal("12.25"))), expenses);
    }

    @Test
    void expensesByTransactionCategory_sameNameWithDifferentPresetFlag_groupsAsSameCategory() {
        TransactionCategory customFood = new TransactionCategory("Food", false);
        List<Transaction> transactions = List.of(
                transaction("10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction("2.25", Direction.OUTFLOW, customFood, CARD));

        List<CategoryExpense<TransactionCategory>> expenses =
                BudgetAnalytics.expensesByTransactionCategory(transactions, FOOD, null);

        assertEquals(List.of(new CategoryExpense<>(FOOD, new BigDecimal("12.25"))), expenses);
    }

    @Test
    void expensesByTransactionCategory_specificCategoryWithNoMatches_returnsZeroPair() {
        List<Transaction> transactions = List.of(
                transaction("10.00", Direction.OUTFLOW, FOOD, CASH));

        List<CategoryExpense<TransactionCategory>> expenses =
                BudgetAnalytics.expensesByTransactionCategory(transactions, UTILITIES, null);

        assertEquals(List.of(new CategoryExpense<>(UTILITIES, BigDecimal.ZERO)), expenses);
    }

    @Test
    void expensesByTransactionCategory_nullInputs_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> BudgetAnalytics.expensesByTransactionCategory(null, null, null));
    }

    @Test
    void expensesByPaymentMethod_allMethods_groupsOutflowsByPaymentMethod() {
        List<Transaction> transactions = List.of(
                transaction("10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction("100.00", Direction.INFLOW, FOOD, CASH),
                transaction("5.50", Direction.OUTFLOW, TRANSPORT, CARD),
                transaction("2.25", Direction.OUTFLOW, FOOD, CASH));

        List<CategoryExpense<PaymentMethod>> expenses = BudgetAnalytics.expensesByPaymentMethod(
                transactions, null, null);

        assertEquals(List.of(
                new CategoryExpense<>(CASH, new BigDecimal("12.25")),
                new CategoryExpense<>(CARD, new BigDecimal("5.50"))), expenses);
    }

    @Test
    void expensesByPaymentMethod_specificMethod_returnsOneItemList() {
        List<Transaction> transactions = List.of(
                transaction("10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction("5.50", Direction.OUTFLOW, TRANSPORT, CARD));

        List<CategoryExpense<PaymentMethod>> expenses =
                BudgetAnalytics.expensesByPaymentMethod(transactions, CARD, null);

        assertEquals(List.of(new CategoryExpense<>(CARD, new BigDecimal("5.50"))), expenses);
    }

    @Test
    void expensesByPaymentMethod_methodAndPeriod_returnsStrictestOneItemList() {
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        List<Transaction> transactions = List.of(
                transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW, TRANSPORT, CARD),
                transaction(LocalDate.of(2026, 9, 30), "2.25", Direction.OUTFLOW, FOOD, CASH));

        List<CategoryExpense<PaymentMethod>> expenses =
                BudgetAnalytics.expensesByPaymentMethod(transactions, CASH, september);

        assertEquals(List.of(new CategoryExpense<>(CASH, new BigDecimal("12.25"))), expenses);
    }

    @Test
    void expensesByPaymentMethod_specificMethodWithNoMatches_returnsZeroPair() {
        List<Transaction> transactions = List.of(
                transaction("10.00", Direction.OUTFLOW, FOOD, CASH));

        List<CategoryExpense<PaymentMethod>> expenses =
                BudgetAnalytics.expensesByPaymentMethod(transactions, BANK_TRANSFER, null);

        assertEquals(List.of(new CategoryExpense<>(BANK_TRANSFER, BigDecimal.ZERO)), expenses);
    }

    @Test
    void expensesByPaymentMethod_nullInputs_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> BudgetAnalytics.expensesByPaymentMethod(null, null, null));
    }

    @Test
    void remainingBudgets_allLimits_returnsRemainingForEachLimit() {
        List<Transaction> transactions = List.of(
                transaction("15.00", Direction.OUTFLOW, FOOD, CASH),
                transaction("5.00", Direction.OUTFLOW, FOOD, CARD),
                transaction("3.50", Direction.OUTFLOW, TRANSPORT, CASH),
                transaction("100.00", Direction.INFLOW, FOOD, CASH));
        List<BudgetLimit> budgetLimits = List.of(
                new BudgetLimit(FOOD, new BigDecimal("50.00")),
                new BudgetLimit(TRANSPORT, new BigDecimal("10.00")));

        List<RemainingBudget> remainingBudgets = BudgetAnalytics.remainingBudgets(transactions, budgetLimits,
                null, null);

        assertEquals(List.of(
                new RemainingBudget(FOOD, new BigDecimal("50.00"), new BigDecimal("20.00"),
                        new BigDecimal("30.00")),
                new RemainingBudget(TRANSPORT, new BigDecimal("10.00"), new BigDecimal("3.50"),
                        new BigDecimal("6.50"))),
                remainingBudgets);
    }

    @Test
    void remainingBudget_specificLimit_returnsOneItemList() {
        List<Transaction> transactions = List.of(
                transaction("15.00", Direction.OUTFLOW, FOOD, CASH));

        List<RemainingBudget> remainingBudget =
                BudgetAnalytics.remainingBudgets(transactions, List.of(new BudgetLimit(FOOD, new BigDecimal("50.00"))),
                        FOOD, null);

        assertEquals(List.of(
                new RemainingBudget(FOOD, new BigDecimal("50.00"), new BigDecimal("15.00"), new BigDecimal("35.00"))),
                remainingBudget);
    }

    @Test
    void remainingBudget_noSpending_returnsFullLimitRemaining() {
        List<Transaction> transactions = List.of(
                transaction("15.00", Direction.OUTFLOW, FOOD, CASH));

        List<RemainingBudget> remainingBudget =
                BudgetAnalytics.remainingBudgets(transactions,
                        List.of(new BudgetLimit(TRANSPORT, new BigDecimal("10.00"))), TRANSPORT, null);

        assertEquals(List.of(
                new RemainingBudget(TRANSPORT, new BigDecimal("10.00"), BigDecimal.ZERO, new BigDecimal("10.00"))),
                remainingBudget);
    }

    @Test
    void remainingBudget_overspent_returnsNegativeRemaining() {
        List<Transaction> transactions = List.of(
                transaction("15.00", Direction.OUTFLOW, FOOD, CASH));

        List<RemainingBudget> remainingBudget =
                BudgetAnalytics.remainingBudgets(transactions, List.of(new BudgetLimit(FOOD, new BigDecimal("10.00"))),
                        FOOD, null);

        assertEquals(List.of(
                new RemainingBudget(FOOD, new BigDecimal("10.00"), new BigDecimal("15.00"), new BigDecimal("-5.00"))),
                remainingBudget);
    }

    @Test
    void remainingBudget_withPeriod_returnsRemainingForPeriodSpendingOnly() {
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        List<Transaction> transactions = List.of(
                transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 1), "15.00", Direction.OUTFLOW, FOOD, CASH),
                transaction(LocalDate.of(2026, 9, 30), "5.00", Direction.OUTFLOW, FOOD, CARD));

        List<RemainingBudget> remainingBudget =
                BudgetAnalytics.remainingBudgets(transactions, List.of(new BudgetLimit(FOOD, new BigDecimal("50.00"))),
                        FOOD, september);

        assertEquals(List.of(
                new RemainingBudget(FOOD, new BigDecimal("50.00"), new BigDecimal("20.00"),
                        new BigDecimal("30.00"))),
                remainingBudget);
    }

    @Test
    void transactionsInPeriod_validPeriod_returnsTransactionsWithinInclusivePeriod() {
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        Transaction before = transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, FOOD, CASH);
        Transaction start = transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW, FOOD, CASH);
        Transaction middle = transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW, TRANSPORT, CARD);
        Transaction end = transaction(LocalDate.of(2026, 9, 30), "2.25", Direction.OUTFLOW, FOOD, CASH);
        Transaction after = transaction(LocalDate.of(2026, 10, 1), "100.00", Direction.OUTFLOW, FOOD, CASH);

        List<Transaction> transactions = BudgetAnalytics.transactionsInPeriod(
                List.of(before, start, middle, end, after),
                september);

        assertEquals(List.of(start, middle, end), transactions);
    }

    @Test
    void transactionsInPeriod_nullPeriod_returnsAllTransactions() {
        Transaction firstTransaction = transaction("10.00", Direction.OUTFLOW, FOOD, CASH);
        Transaction secondTransaction = transaction("5.50", Direction.OUTFLOW, TRANSPORT, CARD);

        List<Transaction> transactions = BudgetAnalytics.transactionsInPeriod(
                List.of(firstTransaction, secondTransaction),
                null);

        assertEquals(List.of(firstTransaction, secondTransaction), transactions);
    }

    @Test
    void remainingBudget_nullInputs_exceptionThrown() {
        assertThrows(NullPointerException.class, () -> BudgetAnalytics.remainingBudgets(null, List.of(), null, null));
        assertThrows(NullPointerException.class, () -> BudgetAnalytics.remainingBudgets(List.of(), null, null, null));
    }

    private Transaction transaction(
            String amount,
            Direction direction,
            TransactionCategory transactionCategory,
            PaymentMethod paymentMethod) {
        return new Transaction(
                DEFAULT_DATE,
                new BigDecimal(amount),
                direction,
                transactionCategory,
                paymentMethod,
                "Transaction");
    }

    private Transaction transaction(
            LocalDate date,
            String amount,
            Direction direction,
            TransactionCategory transactionCategory,
            PaymentMethod paymentMethod) {
        return new Transaction(
                date,
                new BigDecimal(amount),
                direction,
                transactionCategory,
                paymentMethod,
                "Transaction");
    }
}
