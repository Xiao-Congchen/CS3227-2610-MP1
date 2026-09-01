package com.budgetmax;

import java.io.IOException;

import com.budgetmax.controller.BudgetController;
import com.budgetmax.ui.MainViewController;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class BudgetMaxApp extends Application {

    private BudgetController budgetController;

    @Override
    public void start(Stage primaryStage) throws Exception {
        budgetController = BudgetController.defaultController();
        try {
            budgetController.load();
        } catch (IOException e) {
            showError("Could not read the saved data. Starting with an empty budget.", e);
        }

        FXMLLoader loader = new FXMLLoader(getClass().getResource("ui/MainView.fxml"));
        Parent root = loader.load();
        MainViewController controller = loader.getController();
        controller.init(budgetController);

        primaryStage.setTitle("BudgetMax");
        primaryStage.setScene(new Scene(root, 700, 900));
        primaryStage.setOnCloseRequest(event -> saveOnClose());
        primaryStage.show();
    }

    private void saveOnClose() {
        try {
            budgetController.saveOnClose();
        } catch (IOException e) {
            showError("Could not save your data before closing.", e);
        }
    }

    private void showError(String message, Exception cause) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message + " (" + cause.getMessage() + ")");
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
