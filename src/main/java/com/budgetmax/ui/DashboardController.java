package com.budgetmax.ui;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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

    // Pastel fill colors for pie slices/legend swatches.
    private static final String INFLOW_COLOR = "#a8e6a3";
    private static final String OUTFLOW_COLOR = "#f6a6a6";
    private static final String NO_RECORD_COLOR = "#d3d3d3";
    private static final String NO_RECORD_LABEL_TEXT = "No Record";

    // Darker, more legible variants of the same green/red for text - reused from the
    // budget-bar over/under colors below, so the whole dashboard shares one red/green language.
    private static final String POSITIVE_COLOR = "#5cb85c";
    private static final String NEGATIVE_COLOR = "#d9534f";
    private static final String FLOW_VALUE_FONT_STYLE = "-fx-font-size: 20px; -fx-font-weight: bold;";
    private static final String POSITIVE_TEXT_STYLE =
            FLOW_VALUE_FONT_STYLE + " -fx-text-fill: " + POSITIVE_COLOR + ";";
    private static final String NEGATIVE_TEXT_STYLE =
            FLOW_VALUE_FONT_STYLE + " -fx-text-fill: " + NEGATIVE_COLOR + ";";

    private static final String NO_BUDGET_LIMITS_MESSAGE = "No budget limits set yet.";
    private static final String OVER_BUDGET_STYLE = "-fx-accent: " + NEGATIVE_COLOR + ";";
    private static final String UNDER_BUDGET_STYLE = "-fx-accent: " + POSITIVE_COLOR + ";";
    private static final DateTimeFormatter MONTH_LABEL_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private final Map<String, String> categoryColorsByName = new LinkedHashMap<>();
    private final Map<String, PieChart.Data> categoryChartDataByName = new LinkedHashMap<>();
    private final PieChart.Data inflowOutflowNoRecordData = new PieChart.Data(NO_RECORD_LABEL_TEXT, 1);
    private final PieChart.Data categoryNoRecordData = new PieChart.Data(NO_RECORD_LABEL_TEXT, 1);
    private PieChart.Data inflowData;
    private PieChart.Data outflowData;

    @FXML
    private VBox root;

    @FXML
    private Label selectedMonthLabel;

    @FXML
    private Label inflowValueLabel;

    @FXML
    private Label outflowValueLabel;

    @FXML
    private Label netflowValueLabel;

    @FXML
    private PieChart inflowOutflowPieChart;

    @FXML
    private Label inflowOutflowNoRecordLabel;

    @FXML
    private FlowPane inflowOutflowLegend;

    @FXML
    private PieChart categoryPieChart;

    @FXML
    private Label categoryNoRecordLabel;

    @FXML
    private FlowPane categoryLegend;

    @FXML
    private VBox budgetBarsContainer;

    private BudgetController budgetController;
    private YearMonth selectedMonth = YearMonth.now();

    public void init(BudgetController budgetController) {
        this.budgetController = budgetController;
        applyFixedColor(inflowOutflowNoRecordData, NO_RECORD_COLOR);
        applyFixedColor(categoryNoRecordData, NO_RECORD_COLOR);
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

        refreshFlowSummary(periodFilter);
        refreshInflowOutflowBreakdown(periodFilter);
        refreshCategoryBreakdown(periodFilter);
        refreshBudgetBars(periodFilter);

        // Force one top-down layout pass over the whole dashboard after all data is updated,
        // rather than calling layout() on each PieChart individually. JavaFX's layout is
        // top-down (parents size children); forcing two sibling leaf nodes to self-layout
        // separately, out of order relative to their shared parent HBox's own pending pass,
        // left the charts resolving against stale bounds - this only started once the two
        // PieCharts were placed in the same row. One pass on the shared root avoids that.
        root.layout();
    }

    private void refreshFlowSummary(PeriodFilter periodFilter) {
        BigDecimal totalInflow = budgetController.getTotalIncome(null, periodFilter);
        BigDecimal totalOutflow = budgetController.getTotalExpenses(null, periodFilter);
        BigDecimal netFlow = totalInflow.subtract(totalOutflow);

        inflowValueLabel.setText("$" + totalInflow);
        inflowValueLabel.setStyle(POSITIVE_TEXT_STYLE);

        outflowValueLabel.setText("$" + totalOutflow);
        outflowValueLabel.setStyle(NEGATIVE_TEXT_STYLE);

        netflowValueLabel.setText("$" + netFlow);
        netflowValueLabel.setStyle(netFlow.signum() < 0 ? NEGATIVE_TEXT_STYLE : POSITIVE_TEXT_STYLE);
    }

    // Data objects are created once and reused across refreshes instead of replacing the whole
    // list via setAll() with brand-new Data objects every time - the latter makes JavaFX treat
    // it as "remove all slices, add all new slices", whose default animated transition visibly
    // lags. Updating an existing Data object's pieValue animates that one slice smoothly instead.
    private void refreshInflowOutflowBreakdown(PeriodFilter periodFilter) {
        BigDecimal totalInflow = budgetController.getTotalIncome(null, periodFilter);
        BigDecimal totalOutflow = budgetController.getTotalExpenses(null, periodFilter);
        boolean hasData = totalInflow.signum() > 0 || totalOutflow.signum() > 0;

        if (inflowData == null) {
            inflowData = new PieChart.Data("Inflow", 0);
            outflowData = new PieChart.Data("Outflow", 0);
            applyFixedColor(inflowData, INFLOW_COLOR);
            applyFixedColor(outflowData, OUTFLOW_COLOR);
        }
        inflowData.setPieValue(totalInflow.doubleValue());
        outflowData.setPieValue(totalOutflow.doubleValue());

        List<HBox> legendItems = new ArrayList<>();
        if (hasData) {
            addIfAbsent(inflowOutflowPieChart, inflowData);
            addIfAbsent(inflowOutflowPieChart, outflowData);
            legendItems.add(buildLegendItem(INFLOW_COLOR, "Inflow"));
            legendItems.add(buildLegendItem(OUTFLOW_COLOR, "Outflow"));
        } else {
            inflowOutflowPieChart.getData().remove(inflowData);
            inflowOutflowPieChart.getData().remove(outflowData);
        }
        updateNoRecordPlaceholder(inflowOutflowPieChart, inflowOutflowNoRecordLabel, hasData,
                inflowOutflowNoRecordData);

        inflowOutflowLegend.getChildren().setAll(legendItems);
    }

    private void refreshCategoryBreakdown(PeriodFilter periodFilter) {
        List<CategoryExpense<TransactionCategory>> expensesByCategory =
                budgetController.getExpensesByTransactionCategory(null, periodFilter);
        boolean hasData = !expensesByCategory.isEmpty();

        Set<String> currentNames = expensesByCategory.stream()
                .map(expense -> expense.category().name())
                .collect(Collectors.toSet());
        List<String> namesToRemove = categoryChartDataByName.keySet().stream()
                .filter(name -> !currentNames.contains(name))
                .toList();
        for (String name : namesToRemove) {
            categoryPieChart.getData().remove(categoryChartDataByName.remove(name));
        }

        List<HBox> legendItems = new ArrayList<>();
        for (CategoryExpense<TransactionCategory> expense : expensesByCategory) {
            TransactionCategory category = expense.category();
            String name = category.name();
            String color = colorForCategory(category);

            PieChart.Data data = categoryChartDataByName.get(name);
            if (data == null) {
                data = new PieChart.Data(name, expense.amount().doubleValue());
                categoryChartDataByName.put(name, data);
                categoryPieChart.getData().add(data);
                applyFixedColor(data, color);
            } else {
                data.setPieValue(expense.amount().doubleValue());
            }
            legendItems.add(buildLegendItem(color, name));
        }
        updateNoRecordPlaceholder(categoryPieChart, categoryNoRecordLabel, hasData, categoryNoRecordData);

        categoryLegend.getChildren().setAll(legendItems);
    }

    private void addIfAbsent(PieChart chart, PieChart.Data data) {
        if (!chart.getData().contains(data)) {
            chart.getData().add(data);
        }
    }

    // Shows a single grey "No Record" slice with no legend when a chart has nothing to plot,
    // instead of leaving it blank - keeps the visual style consistent across every month.
    private void updateNoRecordPlaceholder(PieChart chart, Label noRecordLabel, boolean hasData,
            PieChart.Data noRecordData) {
        if (hasData) {
            chart.getData().remove(noRecordData);
        } else {
            addIfAbsent(chart, noRecordData);
        }
        noRecordLabel.setVisible(!hasData);
        noRecordLabel.setManaged(!hasData);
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
