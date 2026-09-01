package com.budgetmax.ui;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.budgetmax.controller.BudgetController;
import com.budgetmax.model.Direction;
import com.budgetmax.model.PaymentMethod;
import com.budgetmax.model.Transaction;
import com.budgetmax.model.TransactionCategory;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

public class TransactionEditorController {

    private static final ButtonType DELETE_BUTTON_TYPE = new ButtonType("Delete", ButtonBar.ButtonData.LEFT);
    private static final String DELETE_BUTTON_STYLE = "-fx-background-color: #d9534f; -fx-text-fill: white;";

    @FXML
    private DatePicker dateField;

    @FXML
    private TextField descriptionField;

    @FXML
    private TextField amountField;

    @FXML
    private ComboBox<Direction> directionField;

    @FXML
    private ComboBox<TransactionCategory> categoryField;

    @FXML
    private ComboBox<PaymentMethod> paymentMethodField;

    @FXML
    private Label errorLabel;

    private BudgetController budgetController;
    private Transaction existing;

    public static void showAddDialog(BudgetController budgetController) {
        showDialog(budgetController, null);
    }

    public static void showEditDialog(BudgetController budgetController, Transaction transaction) {
        showDialog(budgetController, transaction);
    }

    private static void showDialog(BudgetController budgetController, Transaction transactionOrNull) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    TransactionEditorController.class.getResource("TransactionEditorDialog.fxml"));
            Parent content = loader.load();
            TransactionEditorController controller = loader.getController();
            controller.initFields(budgetController, transactionOrNull);

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle(transactionOrNull == null ? "Add Transaction" : "Edit Transaction");
            dialog.getDialogPane().setContent(content);
            if (transactionOrNull != null) {
                dialog.getDialogPane().getButtonTypes().add(DELETE_BUTTON_TYPE);
            }
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            if (transactionOrNull != null) {
                dialog.getDialogPane().lookupButton(DELETE_BUTTON_TYPE).setStyle(DELETE_BUTTON_STYLE);
            }

            // A Dialog's OK button closes the dialog on click no matter what, unless the
            // ActionEvent is explicitly consumed - this filter is what keeps it open on
            // invalid input so the error label is actually visible to the user.
            Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
            okButton.addEventFilter(ActionEvent.ACTION, event -> {
                if (!controller.trySave(budgetController)) {
                    event.consume();
                }
            });

            dialog.setResultConverter(buttonType -> {
                if (buttonType == DELETE_BUTTON_TYPE) {
                    budgetController.deleteTransaction(transactionOrNull);
                }
                return null;
            });

            dialog.showAndWait();
        } catch (IOException e) {
            throw new IllegalStateException("Could not load TransactionEditorDialog.fxml", e);
        }
    }

    private void initFields(BudgetController budgetController, Transaction transactionOrNull) {
        this.budgetController = budgetController;
        this.existing = transactionOrNull;

        directionField.getItems().setAll(Direction.values());

        categoryField.getItems().setAll(budgetController.getTransactionCategories());
        categoryField.setConverter(categoryConverter());

        paymentMethodField.getItems().setAll(budgetController.getPaymentMethods());
        paymentMethodField.setConverter(paymentMethodConverter());

        if (transactionOrNull != null) {
            dateField.setValue(transactionOrNull.date());
            descriptionField.setText(transactionOrNull.description());
            amountField.setText(transactionOrNull.amount().toPlainString());
            directionField.setValue(transactionOrNull.direction());
            categoryField.setValue(transactionOrNull.transactionCategory());
            paymentMethodField.setValue(transactionOrNull.paymentMethod());
        } else {
            dateField.setValue(LocalDate.now());
        }
    }

    private StringConverter<TransactionCategory> categoryConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(TransactionCategory category) {
                return category == null ? "" : category.name();
            }

            @Override
            public TransactionCategory fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                TransactionCategory candidate = new TransactionCategory(text, false);
                return budgetController.getTransactionCategories().stream()
                        .filter(existingCategory -> existingCategory.name().equals(candidate.name()))
                        .findFirst()
                        .orElse(candidate);
            }
        };
    }

    private StringConverter<PaymentMethod> paymentMethodConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(PaymentMethod paymentMethod) {
                return paymentMethod == null ? "" : paymentMethod.name();
            }

            @Override
            public PaymentMethod fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                PaymentMethod candidate = new PaymentMethod(text, false);
                return budgetController.getPaymentMethods().stream()
                        .filter(existingMethod -> existingMethod.name().equals(candidate.name()))
                        .findFirst()
                        .orElse(candidate);
            }
        };
    }

    /** Returns true if the transaction was saved (dialog may close); false to keep the dialog open. */
    private boolean trySave(BudgetController budgetController) {
        try {
            BigDecimal amount = new BigDecimal(amountField.getText().trim());
            TransactionCategory category = resolveEditorValue(categoryField);
            PaymentMethod paymentMethod = resolveEditorValue(paymentMethodField);

            Transaction transaction = new Transaction(
                    dateField.getValue(), amount, directionField.getValue(), category, paymentMethod,
                    descriptionField.getText());

            if (existing == null) {
                budgetController.addTransaction(transaction);
            } else {
                budgetController.updateTransaction(existing, transaction);
            }
            return true;
        } catch (IllegalArgumentException | NullPointerException e) {
            // Boundary validation: a bad amount string (NumberFormatException is an
            // IllegalArgumentException) or a required field (date/direction/category/
            // payment method/description) left empty surfaces as one of these two.
            errorLabel.setText("Invalid input: " + e.getMessage());
            return false;
        }
    }

    /** Resolves a possibly-freshly-typed ComboBox value that hasn't been committed via Enter/focus-loss yet. */
    private <T> T resolveEditorValue(ComboBox<T> comboBox) {
        if (comboBox.isEditable() && comboBox.getEditor().getText() != null
                && !comboBox.getEditor().getText().isBlank()) {
            return comboBox.getConverter().fromString(comboBox.getEditor().getText());
        }
        return comboBox.getValue();
    }
}
