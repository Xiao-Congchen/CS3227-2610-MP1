package com.budgetmax.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.budgetmax.model.Direction;
import com.budgetmax.model.PaymentMethod;
import com.budgetmax.model.Transaction;
import com.budgetmax.model.TransactionCategory;

class TransactionStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void saveTransactions_validTransactions_createsDataFolderAndStructuredJson() throws Exception {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        TransactionStorage storage = new TransactionStorage(dataFile);
        Transaction transaction = lunchTransaction();

        storage.saveTransactions(List.of(transaction));

        assertTrue(Files.exists(dataFile));
        JSONObject json = new JSONObject(Files.readString(dataFile));
        JSONArray transactions = json.getJSONArray("transactions");
        JSONObject savedTransaction = transactions.getJSONObject(0);
        assertEquals(transaction.id().toString(), savedTransaction.getString("id"));
        assertEquals("2026-09-01", savedTransaction.getString("date"));
        assertEquals("12.50", savedTransaction.getString("amount"));
        assertEquals("OUTFLOW", savedTransaction.getString("direction"));
        assertEquals("Food", savedTransaction.getJSONObject("transactionCategory").getString("name"));
        assertEquals(true, savedTransaction.getJSONObject("transactionCategory").getBoolean("isPreset"));
        assertEquals("Cash", savedTransaction.getJSONObject("paymentMethod").getString("name"));
        assertEquals(true, savedTransaction.getJSONObject("paymentMethod").getBoolean("isPreset"));
        assertEquals("Lunch", savedTransaction.getString("description"));
    }

    @Test
    void loadTransactions_savedTransactions_preservesTransactionValues() throws Exception {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        TransactionStorage storage = new TransactionStorage(dataFile);
        Transaction transaction = lunchTransaction();

        storage.saveTransactions(List.of(transaction));
        List<Transaction> loadedTransactions = storage.loadTransactions();

        assertEquals(1, loadedTransactions.size());
        Transaction loadedTransaction = loadedTransactions.get(0);
        assertEquals(transaction.id(), loadedTransaction.id());
        assertEquals(transaction.date(), loadedTransaction.date());
        assertEquals(transaction.amount(), loadedTransaction.amount());
        assertEquals(transaction.direction(), loadedTransaction.direction());
        assertEquals(transaction.transactionCategory(), loadedTransaction.transactionCategory());
        assertEquals(transaction.paymentMethod(), loadedTransaction.paymentMethod());
        assertEquals(transaction.description(), loadedTransaction.description());
    }

    @Test
    void saveTransactions_emptyList_savesEmptyTransactionArray() throws Exception {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        TransactionStorage storage = new TransactionStorage(dataFile);

        storage.saveTransactions(List.of());

        JSONObject json = new JSONObject(Files.readString(dataFile));
        assertEquals(0, json.getJSONArray("transactions").length());
    }

    @Test
    void loadTransactions_multipleTransactions_preservesOrder() throws Exception {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        TransactionStorage storage = new TransactionStorage(dataFile);
        Transaction firstTransaction = lunchTransaction();
        Transaction secondTransaction = new Transaction(
                LocalDate.of(2026, 9, 2),
                new BigDecimal("2500.00"),
                Direction.INFLOW,
                new TransactionCategory("Income", true),
                new PaymentMethod("Bank transfer", true),
                "Salary");

        storage.saveTransactions(List.of(firstTransaction, secondTransaction));
        List<Transaction> loadedTransactions = storage.loadTransactions();

        assertEquals(firstTransaction.id(), loadedTransactions.get(0).id());
        assertEquals(secondTransaction.id(), loadedTransactions.get(1).id());
    }

    @Test
    void loadTransactions_customCategoryAndPaymentMethod_preservesCustomValues() throws Exception {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        TransactionStorage storage = new TransactionStorage(dataFile);
        Transaction transaction = new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("42.00"),
                Direction.OUTFLOW,
                new TransactionCategory("  work snacks  ", false),
                new PaymentMethod("  shared card  ", false),
                "Team pantry");

        storage.saveTransactions(List.of(transaction));
        Transaction loadedTransaction = storage.loadTransactions().get(0);

        assertEquals(new TransactionCategory("Work snacks", false), loadedTransaction.transactionCategory());
        assertEquals(new PaymentMethod("Shared card", false), loadedTransaction.paymentMethod());
    }

    @Test
    void loadTransactions_missingFile_returnsEmptyList() throws Exception {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        TransactionStorage storage = new TransactionStorage(dataFile);

        assertEquals(List.of(), storage.loadTransactions());
    }

    @Test
    void loadTransactions_malformedJson_returnsEmptyList() throws IOException {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        Files.createDirectories(dataFile.getParent());
        Files.writeString(dataFile, "{ broken");
        TransactionStorage storage = new TransactionStorage(dataFile);

        assertEquals(List.of(), storage.loadTransactions());
    }

    @Test
    void loadTransactions_missingTransactionsArray_returnsEmptyList() throws IOException {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        Files.createDirectories(dataFile.getParent());
        Files.writeString(dataFile, "{}");
        TransactionStorage storage = new TransactionStorage(dataFile);

        assertEquals(List.of(), storage.loadTransactions());
    }

    @Test
    void loadTransactions_invalidTransaction_returnsEmptyList() throws IOException {
        Path dataFile = tempDir.resolve("data").resolve("budgetdata.json");
        Files.createDirectories(dataFile.getParent());
        Files.writeString(dataFile, """
                {
                  "transactions": [
                    {
                      "id": "not-a-uuid",
                      "date": "2026-09-01",
                      "amount": "12.50",
                      "direction": "OUTFLOW",
                      "transactionCategory": {
                        "name": "Food",
                        "isPreset": true
                      },
                      "paymentMethod": {
                        "name": "Cash",
                        "isPreset": true
                      },
                      "description": "Lunch"
                    }
                  ]
                }
                """);
        TransactionStorage storage = new TransactionStorage(dataFile);

        assertEquals(List.of(), storage.loadTransactions());
    }

    private Transaction lunchTransaction() {
        return new Transaction(
                LocalDate.of(2026, 9, 1),
                new BigDecimal("12.50"),
                Direction.OUTFLOW,
                new TransactionCategory("Food", true),
                new PaymentMethod("Cash", true),
                "Lunch");
    }
}
