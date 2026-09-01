package com.budgetmax.storage;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.budgetmax.model.Direction;
import com.budgetmax.model.PaymentMethod;
import com.budgetmax.model.Transaction;
import com.budgetmax.model.TransactionCategory;

public class TransactionStorage {
    private static final String DEFAULT_DATA_FILE = "budgetdata.json";
    private static final String DEFAULT_DATA_FOLDER = "data";
    private static final String AMOUNT_KEY = "amount";
    private static final String DATE_KEY = "date";
    private static final String DESCRIPTION_KEY = "description";
    private static final String DIRECTION_KEY = "direction";
    private static final String ID_KEY = "id";
    private static final String IS_PRESET_KEY = "isPreset";
    private static final String NAME_KEY = "name";
    private static final String PAYMENT_METHOD_KEY = "paymentMethod";
    private static final String TEMP_FILE_SUFFIX = ".tmp";
    private static final String TRANSACTION_CATEGORY_KEY = "transactionCategory";
    private static final String TRANSACTIONS_KEY = "transactions";

    private final Path dataFile;

    public TransactionStorage(Path dataFile) {
        this.dataFile = Objects.requireNonNull(dataFile, "Data file cannot be null.");
    }

    public static TransactionStorage defaultStorage() {
        return new TransactionStorage(Path.of(DEFAULT_DATA_FOLDER, DEFAULT_DATA_FILE));
    }

    public void saveTransactions(List<Transaction> transactions) throws IOException {
        Objects.requireNonNull(transactions, "Transactions cannot be null.");

        Path parentFolder = dataFile.getParent();
        if (parentFolder != null) {
            Files.createDirectories(parentFolder);
        }

        JSONObject root = new JSONObject();
        JSONArray transactionArray = new JSONArray();
        for (Transaction transaction : transactions) {
            transactionArray.put(toJson(transaction));
        }
        root.put(TRANSACTIONS_KEY, transactionArray);

        Path tempFile = dataFile.resolveSibling(dataFile.getFileName() + TEMP_FILE_SUFFIX);
        Files.writeString(tempFile, root.toString(2));
        try {
            Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(tempFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public List<Transaction> loadTransactions() throws IOException {
        if (!Files.exists(dataFile)) {
            return List.of();
        }

        try {
            JSONObject root = new JSONObject(Files.readString(dataFile));
            JSONArray transactionArray = root.getJSONArray(TRANSACTIONS_KEY);
            List<Transaction> transactions = new ArrayList<>();
            for (int i = 0; i < transactionArray.length(); i++) {
                transactions.add(fromJson(transactionArray.getJSONObject(i)));
            }
            return transactions;
        } catch (IllegalArgumentException | JSONException exception) {
            return List.of();
        }
    }

    private JSONObject toJson(Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction cannot be null.");

        JSONObject json = new JSONObject();
        json.put(ID_KEY, transaction.id().toString());
        json.put(DATE_KEY, transaction.date().toString());
        json.put(AMOUNT_KEY, transaction.amount().toPlainString());
        json.put(DIRECTION_KEY, transaction.direction().name());
        json.put(TRANSACTION_CATEGORY_KEY, toJson(transaction.transactionCategory()));
        json.put(PAYMENT_METHOD_KEY, toJson(transaction.paymentMethod()));
        json.put(DESCRIPTION_KEY, transaction.description());
        return json;
    }

    private JSONObject toJson(TransactionCategory category) {
        JSONObject json = new JSONObject();
        json.put(NAME_KEY, category.name());
        json.put(IS_PRESET_KEY, category.isPreset());
        return json;
    }

    private JSONObject toJson(PaymentMethod paymentMethod) {
        JSONObject json = new JSONObject();
        json.put(NAME_KEY, paymentMethod.name());
        json.put(IS_PRESET_KEY, paymentMethod.isPreset());
        return json;
    }

    private Transaction fromJson(JSONObject json) {
        JSONObject categoryJson = json.getJSONObject(TRANSACTION_CATEGORY_KEY);
        JSONObject paymentMethodJson = json.getJSONObject(PAYMENT_METHOD_KEY);

        return Transaction.restore(
                UUID.fromString(json.getString(ID_KEY)),
                LocalDate.parse(json.getString(DATE_KEY)),
                new BigDecimal(json.getString(AMOUNT_KEY)),
                Direction.valueOf(json.getString(DIRECTION_KEY)),
                new TransactionCategory(categoryJson.getString(NAME_KEY), categoryJson.getBoolean(IS_PRESET_KEY)),
                new PaymentMethod(paymentMethodJson.getString(NAME_KEY), paymentMethodJson.getBoolean(IS_PRESET_KEY)),
                json.getString(DESCRIPTION_KEY));
    }
}
