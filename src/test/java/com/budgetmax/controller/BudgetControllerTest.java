package com.budgetmax.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.budgetmax.model.BudgetLimit;
import com.budgetmax.model.CategoryExpense;
import com.budgetmax.model.Direction;
import com.budgetmax.model.PaymentMethod;
import com.budgetmax.model.PeriodFilter;
import com.budgetmax.model.RemainingBudget;
import com.budgetmax.model.Transaction;
import com.budgetmax.model.TransactionCategory;
import com.budgetmax.storage.BudgetLimitStorage;
import com.budgetmax.storage.TransactionStorage;

class BudgetControllerTest {

    @TempDir
    Path tempDir;

    @Test
    void constructor_newController_startsWithPresetCategoriesAndPaymentMethods() {
        BudgetController controller = newController();

        assertEquals(TransactionCategory.defaultPresets(), controller.getTransactionCategories());
        assertEquals(PaymentMethod.defaultPresets(), controller.getPaymentMethods());
        assertEquals(List.of(), controller.getTransactions());
        assertEquals(List.of(), controller.getBudgetLimits());
    }

    @Test
    void addTransaction_validTransaction_updatesTransactionsAndKnownCategories() {
        BudgetController controller = newController();
        Transaction transaction = customTransaction();

        controller.addTransaction(transaction);

        assertEquals(List.of(transaction), controller.getTransactions());
        assertTrue(controller.getTransactionCategories().contains(transaction.transactionCategory()));
        assertTrue(controller.getPaymentMethods().contains(transaction.paymentMethod()));
    }

    @Test
    void updateTransaction_existingTransaction_replacesTransactionAndTracksNewCategories() {
        BudgetController controller = newController();
        Transaction oldTransaction = foodTransaction();
        Transaction newTransaction = customTransaction();
        controller.addTransaction(oldTransaction);

        controller.updateTransaction(oldTransaction, newTransaction);

        Transaction updatedTransaction = controller.getTransactions().get(0);
        assertEquals(oldTransaction.id(), updatedTransaction.id());
        assertEquals(newTransaction.date(), updatedTransaction.date());
        assertEquals(newTransaction.amount(), updatedTransaction.amount());
        assertEquals(newTransaction.direction(), updatedTransaction.direction());
        assertEquals(newTransaction.transactionCategory(), updatedTransaction.transactionCategory());
        assertEquals(newTransaction.paymentMethod(), updatedTransaction.paymentMethod());
        assertEquals(newTransaction.description(), updatedTransaction.description());
        assertTrue(controller.getTransactionCategories().contains(newTransaction.transactionCategory()));
        assertTrue(controller.getPaymentMethods().contains(newTransaction.paymentMethod()));
    }

    @Test
    void updateTransaction_existingTransaction_preservesExistingId() {
        BudgetController controller = newController();
        Transaction oldTransaction = foodTransaction();
        Transaction newTransaction = customTransaction();
        controller.addTransaction(oldTransaction);

        controller.updateTransaction(oldTransaction, newTransaction);

        assertEquals(oldTransaction.id(), controller.getTransactions().get(0).id());
    }

    @Test
    void updateTransaction_missingTransaction_throwsException() {
        BudgetController controller = newController();

        assertThrows(IllegalArgumentException.class, () -> controller.updateTransaction(
                foodTransaction(),
                customTransaction()));
    }

    @Test
    void deleteTransaction_existingTransaction_removesTransaction() {
        BudgetController controller = newController();
        Transaction transaction = foodTransaction();
        controller.addTransaction(transaction);

        controller.deleteTransaction(transaction);

        assertEquals(List.of(), controller.getTransactions());
    }

    @Test
    void setBudgetLimit_sameCategory_replacesExistingLimit() {
        BudgetController controller = newController();
        BudgetLimit firstLimit = new BudgetLimit(new TransactionCategory("Food", true), new BigDecimal("300.00"));
        BudgetLimit replacementLimit = new BudgetLimit(new TransactionCategory("Food", true), new BigDecimal("450.00"));

        controller.setBudgetLimit(firstLimit);
        controller.setBudgetLimit(replacementLimit);

        assertEquals(List.of(replacementLimit), controller.getBudgetLimits());
    }

    @Test
    void setBudgetLimit_sameCategoryNameWithDifferentPresetFlag_replacesExistingLimit() {
        BudgetController controller = newController();
        BudgetLimit firstLimit = new BudgetLimit(new TransactionCategory("Food", true), new BigDecimal("300.00"));
        BudgetLimit replacementLimit = new BudgetLimit(
                new TransactionCategory("Food", false),
                new BigDecimal("450.00"));

        controller.setBudgetLimit(firstLimit);
        controller.setBudgetLimit(replacementLimit);

        assertEquals(1, controller.getBudgetLimits().size());
        assertEquals(new BigDecimal("450.00"), controller.getBudgetLimits().get(0).monthlyLimit());
    }

    @Test
    void addTransaction_customCategoryWithPresetName_doesNotDuplicateKnownCategoryName() {
        BudgetController controller = newController();
        Transaction transaction = new Transaction(
                LocalDate.of(2026, 9, 2),
                new BigDecimal("8.20"),
                Direction.OUTFLOW,
                new TransactionCategory("Food", false),
                new PaymentMethod("Cash", true),
                "Snack");
        int originalCategoryCount = controller.getTransactionCategories().size();

        controller.addTransaction(transaction);

        assertEquals(originalCategoryCount, controller.getTransactionCategories().size());
    }

    @Test
    void removeBudgetLimit_existingCategory_removesLimit() {
        BudgetController controller = newController();
        BudgetLimit budgetLimit = new BudgetLimit(new TransactionCategory("Food", true), new BigDecimal("300.00"));
        controller.setBudgetLimit(budgetLimit);

        controller.removeBudgetLimit(new TransactionCategory("Food", true));

        assertEquals(List.of(), controller.getBudgetLimits());
    }

    @Test
    void publicObservableLists_directMutation_throwsException() {
        BudgetController controller = newController();

        assertThrows(UnsupportedOperationException.class, () -> controller.getTransactions().add(foodTransaction()));
        assertThrows(UnsupportedOperationException.class, () -> controller.getBudgetLimits().add(
                new BudgetLimit(new TransactionCategory("Food", true), new BigDecimal("300.00"))));
        assertThrows(UnsupportedOperationException.class, () -> controller.getTransactionCategories().add(
                new TransactionCategory("Books", false)));
        assertThrows(UnsupportedOperationException.class, () -> controller.getPaymentMethods().add(
                new PaymentMethod("Voucher", false)));
    }

    @Test
    void load_existingSavedData_populatesObservableState() throws Exception {
        Path transactionFile = tempDir.resolve("data").resolve("budgetdata.json");
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        TransactionStorage transactionStorage = new TransactionStorage(transactionFile);
        BudgetLimitStorage budgetLimitStorage = new BudgetLimitStorage(limitsFile);
        Transaction transaction = customTransaction();
        BudgetLimit budgetLimit = new BudgetLimit(transaction.transactionCategory(), new BigDecimal("100.00"));
        transactionStorage.saveTransactions(List.of(transaction));
        budgetLimitStorage.saveBudgetLimits(List.of(budgetLimit));
        BudgetController controller = new BudgetController(transactionStorage, budgetLimitStorage);

        controller.load();

        assertEquals(1, controller.getTransactions().size());
        assertEquals(transaction.id(), controller.getTransactions().get(0).id());
        assertEquals(List.of(budgetLimit), controller.getBudgetLimits());
        assertTrue(controller.getTransactionCategories().contains(transaction.transactionCategory()));
        assertTrue(controller.getPaymentMethods().contains(transaction.paymentMethod()));
    }

    @Test
    void load_budgetLimitStorageFails_doesNotPartiallyMutateState() throws Exception {
        Path transactionFile = tempDir.resolve("data").resolve("budgetdata.json");
        TransactionStorage transactionStorage = new TransactionStorage(transactionFile);
        Transaction transaction = customTransaction();
        transactionStorage.saveTransactions(List.of(transaction));
        BudgetController controller = new BudgetController(
                transactionStorage,
                new FailingLoadBudgetLimitStorage(tempDir.resolve("data").resolve("limits.JSON")));

        assertThrows(IOException.class, controller::load);

        assertEquals(List.of(), controller.getTransactions());
        assertEquals(List.of(), controller.getBudgetLimits());
    }

    @Test
    void saveOnClose_currentState_persistsTransactionsAndBudgetLimits() throws Exception {
        Path transactionFile = tempDir.resolve("data").resolve("budgetdata.json");
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        TransactionStorage transactionStorage = new TransactionStorage(transactionFile);
        BudgetLimitStorage budgetLimitStorage = new BudgetLimitStorage(limitsFile);
        BudgetController controller = new BudgetController(transactionStorage, budgetLimitStorage);
        Transaction transaction = foodTransaction();
        BudgetLimit budgetLimit = new BudgetLimit(transaction.transactionCategory(), new BigDecimal("300.00"));
        controller.addTransaction(transaction);
        controller.setBudgetLimit(budgetLimit);

        controller.saveOnClose();

        assertEquals(transaction.id(), transactionStorage.loadTransactions().get(0).id());
        assertEquals(List.of(budgetLimit), budgetLimitStorage.loadBudgetLimits());
    }

    @Test
    void saveOnClose_noBudgetLimits_doesNotSaveLimitsFile() throws Exception {
        Path transactionFile = tempDir.resolve("data").resolve("budgetdata.json");
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetController controller = new BudgetController(
                new TransactionStorage(transactionFile),
                new BudgetLimitStorage(limitsFile));

        controller.saveOnClose();

        assertFalse(limitsFile.toFile().exists());
    }

    @Test
    void getTransactions_withPeriod_returnsMatchingTransactions() {
        BudgetController controller = newController();
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        Transaction august = transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW,
                new TransactionCategory("Food", true), new PaymentMethod("Cash", true));
        Transaction septemberStart = transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW,
                new TransactionCategory("Food", true), new PaymentMethod("Cash", true));
        Transaction septemberEnd = transaction(LocalDate.of(2026, 9, 30), "5.00", Direction.OUTFLOW,
                new TransactionCategory("Transport", true), new PaymentMethod("Credit card", true));
        controller.addTransaction(august);
        controller.addTransaction(septemberStart);
        controller.addTransaction(septemberEnd);

        assertEquals(List.of(septemberStart, septemberEnd), controller.queryTransactions(september));
    }

    @Test
    void queryTransactions_nullPeriod_returnsAllTransactionsSnapshot() {
        BudgetController controller = newController();
        Transaction firstTransaction = foodTransaction();
        Transaction secondTransaction = customTransaction();
        controller.addTransaction(firstTransaction);
        controller.addTransaction(secondTransaction);

        List<Transaction> transactions = controller.queryTransactions(null);

        assertEquals(List.of(firstTransaction, secondTransaction), transactions);
        assertThrows(UnsupportedOperationException.class, () -> transactions.add(foodTransaction()));
    }

    @Test
    void getTotalExpenses_categoryAndPeriod_returnsStrictestTotal() {
        BudgetController controller = newController();
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        TransactionCategory food = new TransactionCategory("Food", true);
        TransactionCategory transport = new TransactionCategory("Transport", true);
        controller.addTransaction(transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, food,
                new PaymentMethod("Cash", true)));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW, food,
                new PaymentMethod("Cash", true)));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 30), "2.25", Direction.OUTFLOW, food,
                new PaymentMethod("Credit card", true)));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW, transport,
                new PaymentMethod("Cash", true)));

        assertEquals(new BigDecimal("12.25"), controller.getTotalExpenses(food, september));
    }

    @Test
    void getExpensesByTransactionCategory_periodOnly_groupsMatchingTransactions() {
        BudgetController controller = newController();
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        TransactionCategory food = new TransactionCategory("Food", true);
        TransactionCategory transport = new TransactionCategory("Transport", true);
        controller.addTransaction(transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, food,
                new PaymentMethod("Cash", true)));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW, food,
                new PaymentMethod("Cash", true)));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW, transport,
                new PaymentMethod("Credit card", true)));

        List<CategoryExpense<TransactionCategory>> expenses = controller.getExpensesByTransactionCategory(
                null, september);

        assertEquals(List.of(
                new CategoryExpense<>(food, new BigDecimal("10.00")),
                new CategoryExpense<>(transport, new BigDecimal("5.50"))), expenses);
    }

    @Test
    void getExpensesByPaymentMethod_paymentMethodAndPeriod_returnsStrictestOneItemList() {
        BudgetController controller = newController();
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        PaymentMethod cash = new PaymentMethod("Cash", true);
        controller.addTransaction(transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW,
                new TransactionCategory("Food", true), cash));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 1), "10.00", Direction.OUTFLOW,
                new TransactionCategory("Food", true), cash));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 15), "5.50", Direction.OUTFLOW,
                new TransactionCategory("Transport", true), new PaymentMethod("Credit card", true)));

        List<CategoryExpense<PaymentMethod>> expenses = controller.getExpensesByPaymentMethod(cash, september);

        assertEquals(List.of(new CategoryExpense<>(cash, new BigDecimal("10.00"))), expenses);
    }

    @Test
    void getRemainingBudget_budgetLimitAndPeriod_returnsPeriodRemaining() {
        BudgetController controller = newController();
        PeriodFilter september = new PeriodFilter(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        TransactionCategory food = new TransactionCategory("Food", true);
        BudgetLimit foodLimit = new BudgetLimit(food, new BigDecimal("50.00"));
        controller.setBudgetLimit(foodLimit);
        controller.addTransaction(transaction(LocalDate.of(2026, 8, 31), "100.00", Direction.OUTFLOW, food,
                new PaymentMethod("Cash", true)));
        controller.addTransaction(transaction(LocalDate.of(2026, 9, 1), "15.00", Direction.OUTFLOW, food,
                new PaymentMethod("Cash", true)));

        List<RemainingBudget> remainingBudget = controller.getRemainingBudgets(food, september);

        assertEquals(List.of(
                new RemainingBudget(food, new BigDecimal("50.00"), new BigDecimal("15.00"),
                        new BigDecimal("35.00"))),
                remainingBudget);
    }

    private BudgetController newController() {
        return new BudgetController(
                new TransactionStorage(tempDir.resolve("data").resolve("budgetdata.json")),
                new BudgetLimitStorage(tempDir.resolve("data").resolve("limits.JSON")));
    }

    private Transaction foodTransaction() {
        return new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("12.50"),
                Direction.OUTFLOW,
                new TransactionCategory("Food", true),
                new PaymentMethod("Cash", true),
                "Lunch");
    }

    private Transaction customTransaction() {
        return new Transaction(
                LocalDate.of(2026, 9, 2),
                new BigDecimal("8.20"),
                Direction.OUTFLOW,
                new TransactionCategory("  work snacks  ", false),
                new PaymentMethod("  shared card  ", false),
                "Pantry");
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

    private static class FailingLoadBudgetLimitStorage extends BudgetLimitStorage {

        FailingLoadBudgetLimitStorage(Path limitsFile) {
            super(limitsFile);
        }

        @Override
        public List<BudgetLimit> loadBudgetLimits() throws IOException {
            throw new IOException("Test load failure.");
        }
    }
}
