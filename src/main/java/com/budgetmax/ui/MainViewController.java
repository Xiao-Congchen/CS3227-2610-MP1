package com.budgetmax.ui;

import com.budgetmax.controller.BudgetController;

import javafx.fxml.FXML;

public class MainViewController {

    @FXML
    private DashboardController dashboardController;

    @FXML
    private TransactionListController transactionListController;

    public void init(BudgetController budgetController) {
        dashboardController.init(budgetController);
        transactionListController.init(budgetController);
    }
}
