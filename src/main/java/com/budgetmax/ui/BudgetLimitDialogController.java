package com.budgetmax.ui;

import java.io.IOException;
import java.math.BigDecimal;

import com.budgetmax.controller.BudgetController;
import com.budgetmax.model.BudgetLimit;
import com.budgetmax.model.TransactionCategory;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

public class BudgetLimitDialogController {

    private static final ButtonType DELETE_BUTTON_TYPE = new ButtonType("Delete", ButtonBar.ButtonData.LEFT);
    private static final String DELETE_BUTTON_STYLE = "-fx-background-color: #d9534f; -fx-text-fill: white;";

    @FXML
    private ComboBox<TransactionCategory> categoryField;

    @FXML
    private TextField monthlyLimitField;

    @FXML
    private Label errorLabel;

    private BudgetController budgetController;
    private BudgetLimit existing;

    public static void showAddDialog(BudgetController budgetController) {
        showDialog(budgetController, null);
    }

    public static void showEditDialog(BudgetController budgetController, BudgetLimit budgetLimit) {
        showDialog(budgetController, budgetLimit);
    }

    private static void showDialog(BudgetController budgetController, BudgetLimit existingOrNull) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    BudgetLimitDialogController.class.getResource("BudgetLimitDialog.fxml"));
            Parent content = loader.load();
            BudgetLimitDialogController controller = loader.getController();
            controller.initFields(budgetController, existingOrNull);

            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle(existingOrNull == null ? "Add Budget" : "Edit Budget");
            dialog.getDialogPane().setContent(content);
            if (existingOrNull != null) {
                dialog.getDialogPane().getButtonTypes().add(DELETE_BUTTON_TYPE);
            }
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            if (existingOrNull != null) {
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
                    budgetController.removeBudgetLimit(existingOrNull.category());
                }
                return null;
            });

            dialog.showAndWait();
        } catch (IOException e) {
            throw new IllegalStateException("Could not load BudgetLimitDialog.fxml", e);
        }
    }

    private void initFields(BudgetController budgetController, BudgetLimit existingOrNull) {
        this.budgetController = budgetController;
        this.existing = existingOrNull;

        categoryField.getItems().setAll(budgetController.getTransactionCategories());
        categoryField.setConverter(categoryConverter());

        if (existingOrNull != null) {
            categoryField.setValue(existingOrNull.category());
            // Editing a budget keeps its category fixed - allowing a category change here would
            // upsert a limit under the new category via setBudgetLimit() while leaving the old
            // category's limit orphaned. Use Delete + Add Budget to move a limit to a different
            // category instead.
            categoryField.setDisable(true);
            monthlyLimitField.setText(existingOrNull.monthlyLimit().toPlainString());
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

    /** Returns true if the budget limit was saved (dialog may close); false to keep the dialog open. */
    private boolean trySave(BudgetController budgetController) {
        try {
            BigDecimal monthlyLimit = new BigDecimal(monthlyLimitField.getText().trim());
            TransactionCategory category = existing != null ? existing.category() : resolveEditorValue();

            budgetController.setBudgetLimit(new BudgetLimit(category, monthlyLimit));
            return true;
        } catch (IllegalArgumentException | NullPointerException e) {
            // Boundary validation: a bad limit string, a negative limit, or a missing category.
            errorLabel.setText("Invalid input: " + e.getMessage());
            return false;
        }
    }

    /** Resolves a possibly-freshly-typed ComboBox value that hasn't been committed via Enter/focus-loss yet. */
    private TransactionCategory resolveEditorValue() {
        String editorText = categoryField.getEditor().getText();
        if (editorText != null && !editorText.isBlank()) {
            return categoryField.getConverter().fromString(editorText);
        }
        return categoryField.getValue();
    }
}
