package com.budgetmax.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.budgetmax.model.BudgetLimit;
import com.budgetmax.model.TransactionCategory;

class BudgetLimitStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void saveBudgetLimits_validLimits_createsDataFolderAndStructuredJson() throws Exception {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);
        BudgetLimit budgetLimit = foodLimit();

        storage.saveBudgetLimits(List.of(budgetLimit));

        assertTrue(Files.exists(limitsFile));
        JSONObject json = new JSONObject(Files.readString(limitsFile));
        JSONArray limits = json.getJSONArray("limits");
        JSONObject savedLimit = limits.getJSONObject(0);
        JSONObject savedCategory = savedLimit.getJSONObject("category");
        assertEquals("Food", savedCategory.getString("name"));
        assertEquals(true, savedCategory.getBoolean("isPreset"));
        assertEquals("300.00", savedLimit.getString("monthlyLimit"));
    }

    @Test
    void loadBudgetLimits_savedLimits_preservesLimitValues() throws Exception {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);
        BudgetLimit budgetLimit = foodLimit();

        storage.saveBudgetLimits(List.of(budgetLimit));
        List<BudgetLimit> loadedLimits = storage.loadBudgetLimits();

        assertEquals(List.of(budgetLimit), loadedLimits);
    }

    @Test
    void saveBudgetLimits_emptyList_doesNotCreateFile() throws Exception {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);

        storage.saveBudgetLimits(List.of());

        assertFalse(Files.exists(limitsFile));
    }

    @Test
    void saveBudgetLimits_emptyList_removesExistingFile() throws Exception {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);
        storage.saveBudgetLimits(List.of(foodLimit()));

        storage.saveBudgetLimits(List.of());

        assertFalse(Files.exists(limitsFile));
    }

    @Test
    void loadBudgetLimits_missingFile_returnsEmptyList() throws Exception {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);

        assertEquals(List.of(), storage.loadBudgetLimits());
    }

    @Test
    void loadBudgetLimits_multipleLimits_preservesOrder() throws Exception {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);
        BudgetLimit foodLimit = foodLimit();
        BudgetLimit transportLimit = new BudgetLimit(
                new TransactionCategory("Transport", true),
                new BigDecimal("80.00"));

        storage.saveBudgetLimits(List.of(foodLimit, transportLimit));
        List<BudgetLimit> loadedLimits = storage.loadBudgetLimits();

        assertEquals(foodLimit, loadedLimits.get(0));
        assertEquals(transportLimit, loadedLimits.get(1));
    }

    @Test
    void loadBudgetLimits_customCategory_preservesCustomValue() throws Exception {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);
        BudgetLimit budgetLimit = new BudgetLimit(
                new TransactionCategory("  work snacks  ", false),
                new BigDecimal("42.00"));

        storage.saveBudgetLimits(List.of(budgetLimit));
        BudgetLimit loadedLimit = storage.loadBudgetLimits().get(0);

        assertEquals(new TransactionCategory("Work snacks", false), loadedLimit.category());
        assertEquals(new BigDecimal("42.00"), loadedLimit.monthlyLimit());
    }

    @Test
    void loadBudgetLimits_malformedJson_returnsEmptyList() throws IOException {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        Files.createDirectories(limitsFile.getParent());
        Files.writeString(limitsFile, "{ broken");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);

        assertEquals(List.of(), storage.loadBudgetLimits());
    }

    @Test
    void loadBudgetLimits_missingLimitsArray_returnsEmptyList() throws IOException {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        Files.createDirectories(limitsFile.getParent());
        Files.writeString(limitsFile, "{}");
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);

        assertEquals(List.of(), storage.loadBudgetLimits());
    }

    @Test
    void loadBudgetLimits_invalidLimit_returnsEmptyList() throws IOException {
        Path limitsFile = tempDir.resolve("data").resolve("limits.JSON");
        Files.createDirectories(limitsFile.getParent());
        Files.writeString(limitsFile, """
                {
                  "limits": [
                    {
                      "category": {
                        "name": "Food",
                        "isPreset": true
                      },
                      "monthlyLimit": "-1.00"
                    }
                  ]
                }
                """);
        BudgetLimitStorage storage = new BudgetLimitStorage(limitsFile);

        assertEquals(List.of(), storage.loadBudgetLimits());
    }

    private BudgetLimit foodLimit() {
        return new BudgetLimit(new TransactionCategory("Food", true), new BigDecimal("300.00"));
    }
}
