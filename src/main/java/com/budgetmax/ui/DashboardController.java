package com.budgetmax.ui;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.budgetmax.controller.BudgetController;
import com.budgetmax.model.BudgetLimit;
import com.budgetmax.model.CategoryExpense;
import com.budgetmax.model.PeriodFilter;
import com.budgetmax.model.RemainingBudget;
import com.budgetmax.model.TransactionCategory;

import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class DashboardController {

    // A fixed categorical palette (Tableau 10) so each category keeps the same color across
    // refreshes - PieChart otherwise assigns color purely by list position, which reshuffles
    // whenever a category's first-appearance order in the transaction list changes.
    private static final List<String> CATEGORY_COLOR_PALETTE = List.of(
            "#4e79a7", "#f28e2b", "#e15759", "#76b7b2", "#59a14f",
            "#edc948", "#b07aa1", "#ff9da7", "#9c755f", "#bab0ac");

    private static final String INFLOW_COLOR = "#a8e6a3";
    private static final String OUTFLOW_COLOR = "#f6a6a6";
    private static final String NO_BUDGET_LIMITS_MESSAGE = "No budget limits set yet.";
    private static final String OVER_BUDGET_STYLE = "-fx-accent: #d9534f;";
    private static final String UNDER_BUDGET_STYLE = "-fx-accent: #5cb85c;";
    private static final DateTimeFormatter MONTH_LABEL_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private final Map<String, String> categoryColorsByName = new LinkedHashMap<>();

    @FXML
    private Label selectedMonthLabel;

    @FXML
    private Label totalExpensesLabel;

    @FXML
    private PieChart inflowOutflowPieChart;

    @FXML
    private FlowPane inflowOutflowLegend;

    @FXML
    private PieChart categoryPieChart;

    @FXML
    private FlowPane categoryLegend;

    @FXML
    private VBox budgetBarsContainer;

    private BudgetController budgetController;
    private YearMonth selectedMonth = YearMonth.now();

    public void init(BudgetController budgetController) {
        this.budgetController = budgetController;
        budgetController.getTransactions().addListener((ListChangeListener<Object>) change -> refresh());
        budgetController.getBudgetLimits().addListener((ListChangeListener<Object>) change -> refresh());
        refresh();
    }

    @FXML
    private void onPreviousMonth() {
        selectedMonth = selectedMonth.minusMonths(1);
        refresh();
    }

    @FXML
    private void onNextMonth() {
        selectedMonth = selectedMonth.plusMonths(1);
        refresh();
    }

    @FXML
    private void onAddBudget() {
        BudgetLimitDialogController.showAddDialog(budgetController);
    }

    private void refresh() {
        selectedMonthLabel.setText(selectedMonth.format(MONTH_LABEL_FORMAT));
        PeriodFilter periodFilter = new PeriodFilter(selectedMonth.atDay(1), selectedMonth.atEndOfMonth());

        refreshTotalExpenses(periodFilter);
        refreshInflowOutflowBreakdown(periodFilter);
        refreshCategoryBreakdown(periodFilter);
        refreshBudgetBars(periodFilter);
    }

    private void refreshTotalExpenses(PeriodFilter periodFilter) {
        BigDecimal totalExpenses = budgetController.getTotalExpenses(null, periodFilter);
        totalExpensesLabel.setText("Total Expenses: $" + totalExpenses);
    }

    private void refreshInflowOutflowBreakdown(PeriodFilter periodFilter) {
        BigDecimal totalInflow = budgetController.getTotalIncome(null, periodFilter);
        BigDecimal totalOutflow = budgetController.getTotalExpenses(null, periodFilter);

        PieChart.Data inflowData = new PieChart.Data("Inflow", totalInflow.doubleValue());
        PieChart.Data outflowData = new PieChart.Data("Outflow", totalOutflow.doubleValue());
        inflowOutflowPieChart.getData().setAll(inflowData, outflowData);

        applyFixedColor(inflowData, INFLOW_COLOR);
        applyFixedColor(outflowData, OUTFLOW_COLOR);

        inflowOutflowLegend.getChildren().setAll(
                buildLegendItem(INFLOW_COLOR, "Inflow"),
                buildLegendItem(OUTFLOW_COLOR, "Outflow"));
    }

    private void refreshCategoryBreakdown(PeriodFilter periodFilter) {
        List<CategoryExpense<TransactionCategory>> expensesByCategory =
                budgetController.getExpensesByTransactionCategory(null, periodFilter);

        List<PieChart.Data> chartData = expensesByCategory.stream()
                .map(expense -> new PieChart.Data(expense.category().name(), expense.amount().doubleValue()))
                .toList();
        categoryPieChart.getData().setAll(chartData);

        List<HBox> legendItems = new ArrayList<>();
        for (int i = 0; i < chartData.size(); i++) {
            TransactionCategory category = expensesByCategory.get(i).category();
            String color = colorForCategory(category);
            applyFixedColor(chartData.get(i), color);
            legendItems.add(buildLegendItem(color, category.name()));
        }
        categoryLegend.getChildren().setAll(legendItems);
    }

    private HBox buildLegendItem(String color, String label) {
        Region swatch = new Region();
        swatch.setMinSize(12, 12);
        swatch.setPrefSize(12, 12);
        swatch.setMaxSize(12, 12);
        swatch.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 2;");

        HBox item = new HBox(4, swatch, new Label(label));
        item.setAlignment(Pos.CENTER_LEFT);
        return item;
    }

    private void refreshBudgetBars(PeriodFilter periodFilter) {
        List<RemainingBudget> remainingBudgets = budgetController.getRemainingBudgets(null, periodFilter);
        if (remainingBudgets.isEmpty()) {
            budgetBarsContainer.getChildren().setAll(new Label(NO_BUDGET_LIMITS_MESSAGE));
            return;
        }
        budgetBarsContainer.getChildren().setAll(remainingBudgets.stream()
                .map(this::buildBudgetBarRow)
                .toList());
    }

    private void applyFixedColor(PieChart.Data data, String color) {
        String style = "-fx-pie-color: " + color + ";";
        if (data.getNode() != null) {
            data.getNode().setStyle(style);
        }
        data.nodeProperty().addListener((observable, oldNode, newNode) -> {
            if (newNode != null) {
                newNode.setStyle(style);
            }
        });
    }

    private String colorForCategory(TransactionCategory category) {
        return categoryColorsByName.computeIfAbsent(category.name(),
                name -> CATEGORY_COLOR_PALETTE.get(categoryColorsByName.size() % CATEGORY_COLOR_PALETTE.size()));
    }

    private HBox buildBudgetBarRow(RemainingBudget remainingBudget) {
        boolean overBudget = remainingBudget.remaining().signum() < 0;

        ProgressBar progressBar = new ProgressBar(progressRatio(remainingBudget));
        progressBar.setStyle(overBudget ? OVER_BUDGET_STYLE : UNDER_BUDGET_STYLE);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(progressBar, Priority.ALWAYS);

        Label label = new Label(remainingBudget.category().name()
                + ": $" + remainingBudget.spent() + " / $" + remainingBudget.limit());
        HBox row = new HBox(8, label, progressBar);
        row.setFillHeight(true);
        row.setCursor(Cursor.HAND);
        row.setOnMouseClicked(event -> BudgetLimitDialogController.showEditDialog(budgetController,
                new BudgetLimit(remainingBudget.category(), remainingBudget.limit())));
        return row;
    }

    private double progressRatio(RemainingBudget remainingBudget) {
        if (remainingBudget.limit().signum() == 0) {
            return remainingBudget.spent().signum() > 0 ? 1.0 : 0.0;
        }
        double ratio = remainingBudget.spent().doubleValue() / remainingBudget.limit().doubleValue();
        return Math.min(ratio, 1.0);
    }
}
