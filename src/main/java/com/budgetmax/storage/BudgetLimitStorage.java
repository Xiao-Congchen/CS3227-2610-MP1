package com.budgetmax.storage;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.budgetmax.model.BudgetLimit;
import com.budgetmax.model.TransactionCategory;

public class BudgetLimitStorage {
    private static final String CATEGORY_KEY = "category";
    private static final String DEFAULT_DATA_FILE = "limits.JSON";
    private static final String DEFAULT_DATA_FOLDER = "data";
    private static final String IS_PRESET_KEY = "isPreset";
    private static final String LIMITS_KEY = "limits";
    private static final String MONTHLY_LIMIT_KEY = "monthlyLimit";
    private static final String NAME_KEY = "name";
    private static final String TEMP_FILE_SUFFIX = ".tmp";

    private final Path limitsFile;

    public BudgetLimitStorage(Path limitsFile) {
        this.limitsFile = Objects.requireNonNull(limitsFile, "Limits file cannot be null.");
    }

    public static BudgetLimitStorage defaultStorage() {
        return new BudgetLimitStorage(Path.of(DEFAULT_DATA_FOLDER, DEFAULT_DATA_FILE));
    }

    public void saveBudgetLimits(List<BudgetLimit> budgetLimits) throws IOException {
        Objects.requireNonNull(budgetLimits, "Budget limits cannot be null.");

        if (budgetLimits.isEmpty()) {
            Files.deleteIfExists(limitsFile);
            return;
        }

        Path parentFolder = limitsFile.getParent();
        if (parentFolder != null) {
            Files.createDirectories(parentFolder);
        }

        JSONObject root = new JSONObject();
        JSONArray limitArray = new JSONArray();
        for (BudgetLimit budgetLimit : budgetLimits) {
            limitArray.put(toJson(budgetLimit));
        }
        root.put(LIMITS_KEY, limitArray);

        Path tempFile = limitsFile.resolveSibling(limitsFile.getFileName() + TEMP_FILE_SUFFIX);
        Files.writeString(tempFile, root.toString(2));
        try {
            Files.move(tempFile, limitsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(tempFile, limitsFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public List<BudgetLimit> loadBudgetLimits() throws IOException {
        if (!Files.exists(limitsFile)) {
            return List.of();
        }

        try {
            JSONObject root = new JSONObject(Files.readString(limitsFile));
            JSONArray limitArray = root.getJSONArray(LIMITS_KEY);
            List<BudgetLimit> budgetLimits = new ArrayList<>();
            for (int i = 0; i < limitArray.length(); i++) {
                budgetLimits.add(fromJson(limitArray.getJSONObject(i)));
            }
            return budgetLimits;
        } catch (IllegalArgumentException | JSONException exception) {
            return List.of();
        }
    }

    private JSONObject toJson(BudgetLimit budgetLimit) {
        Objects.requireNonNull(budgetLimit, "Budget limit cannot be null.");

        JSONObject json = new JSONObject();
        json.put(CATEGORY_KEY, toJson(budgetLimit.category()));
        json.put(MONTHLY_LIMIT_KEY, budgetLimit.monthlyLimit().toPlainString());
        return json;
    }

    private JSONObject toJson(TransactionCategory category) {
        JSONObject json = new JSONObject();
        json.put(NAME_KEY, category.name());
        json.put(IS_PRESET_KEY, category.isPreset());
        return json;
    }

    private BudgetLimit fromJson(JSONObject json) {
        JSONObject categoryJson = json.getJSONObject(CATEGORY_KEY);
        return new BudgetLimit(
                new TransactionCategory(categoryJson.getString(NAME_KEY), categoryJson.getBoolean(IS_PRESET_KEY)),
                new BigDecimal(json.getString(MONTHLY_LIMIT_KEY)));
    }
}
