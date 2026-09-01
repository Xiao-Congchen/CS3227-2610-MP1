package com.budgetmax.ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import com.budgetmax.controller.BudgetController;
import com.budgetmax.model.Transaction;
import com.budgetmax.model.TransactionCategory;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseButton;
import javafx.util.StringConverter;

public class TransactionListController {

    private static final String ALL_CATEGORIES_LABEL = "All Categories";
    private static final String DATE_PROMPT = "yyyy-MM-dd";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @FXML
    private ComboBox<TransactionCategory> categoryFilter;

    @FXML
    private DatePicker fromDatePicker;

    @FXML
    private DatePicker toDatePicker;

    @FXML
    private TableView<Transaction> transactionTable;

    @FXML
    private TableColumn<Transaction, LocalDate> dateColumn;

    @FXML
    private TableColumn<Transaction, String> descriptionColumn;

    @FXML
    private TableColumn<Transaction, String> categoryColumn;

    @FXML
    private TableColumn<Transaction, String> directionColumn;

    @FXML
    private TableColumn<Transaction, String> amountColumn;

    private BudgetController budgetController;
    private FilteredList<Transaction> filteredTransactions;

    public void init(BudgetController budgetController) {
        this.budgetController = budgetController;

        setUpColumns();
        setUpTable();
        setUpCategoryFilter();
        setUpDatePickers();
        setUpFilterListeners();
        setUpRowDoubleClickToEdit();
    }

    // DatePicker's default text parser uses the system locale's date format. If a typed date
    // doesn't match that format, the field silently never commits a value - getValue() stays
    // null forever, so the filter never engages. An explicit, locale-independent converter
    // makes typed input behave predictably regardless of the machine's locale.
    private void setUpDatePickers() {
        StringConverter<LocalDate> converter = new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_FORMAT.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(text.trim(), DATE_FORMAT);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        };
        fromDatePicker.setConverter(converter);
        fromDatePicker.setPromptText(DATE_PROMPT);
        toDatePicker.setConverter(converter);
        toDatePicker.setPromptText(DATE_PROMPT);
    }

    private void setUpColumns() {
        dateColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().date()));
        descriptionColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().description()));
        categoryColumn.setCellValueFactory(data ->
                new SimpleStringProperty(data.getValue().transactionCategory().name()));
        directionColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().direction().name()));
        amountColumn.setCellValueFactory(data -> new SimpleStringProperty("$" + data.getValue().amount()));
    }

    private void setUpTable() {
        filteredTransactions = new FilteredList<>(budgetController.getTransactions(), transaction -> true);
        SortedList<Transaction> sortedTransactions = new SortedList<>(filteredTransactions);
        sortedTransactions.comparatorProperty().bind(transactionTable.comparatorProperty());
        transactionTable.setItems(sortedTransactions);
        transactionTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        // Columns' prefWidths sum to less than the table's actual width, which otherwise leaves
        // a blank unlabeled strip after the last column that reads as a phantom extra column.
        transactionTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void setUpCategoryFilter() {
        categoryFilter.setItems(FXCollections.observableArrayList());
        categoryFilter.getItems().add(null);
        categoryFilter.getItems().addAll(budgetController.getTransactionCategories());
        categoryFilter.setValue(null);
        categoryFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(TransactionCategory category) {
                return category == null ? ALL_CATEGORIES_LABEL : category.name();
            }

            @Override
            public TransactionCategory fromString(String text) {
                throw new UnsupportedOperationException("Category filter is not editable.");
            }
        });
    }

    private void setUpFilterListeners() {
        categoryFilter.valueProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        fromDatePicker.valueProperty().addListener((observable, oldValue, newValue) -> applyFilter());
        toDatePicker.valueProperty().addListener((observable, oldValue, newValue) -> applyFilter());
    }

    private void setUpRowDoubleClickToEdit() {
        transactionTable.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    TransactionEditorController.showEditDialog(budgetController, selected);
                }
            }
        });
    }

    private void applyFilter() {
        TransactionCategory selectedCategory = categoryFilter.getValue();
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();

        filteredTransactions.setPredicate(transaction -> {
            if (selectedCategory != null
                    && !transaction.transactionCategory().name().equals(selectedCategory.name())) {
                return false;
            }
            if (fromDate != null && transaction.date().isBefore(fromDate)) {
                return false;
            }
            return toDate == null || !transaction.date().isAfter(toDate);
        });
    }

    @FXML
    private void onAddTransaction() {
        TransactionEditorController.showAddDialog(budgetController);
    }
}
