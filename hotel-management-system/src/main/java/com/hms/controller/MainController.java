package com.hms.controller;

import com.hms.util.AlertUtil;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;

public class MainController {

    @FXML
    private BorderPane mainBorderPane;

    @FXML
    private Button btnDashboard;

    @FXML
    private Button btnRooms;

    @FXML
    private Button btnCustomers;

    @FXML
    private Button btnBookings;

    @FXML
    private Button btnBilling;

    @FXML
    public void initialize() {
        loadView("dashboard-view.fxml");
        setActiveButton(btnDashboard);
    }

    @FXML
    private void showDashboard() {
        loadView("dashboard-view.fxml");
        setActiveButton(btnDashboard);
    }

    @FXML
    private void showRooms() {
        loadView("rooms-view.fxml");
        setActiveButton(btnRooms);
    }

    @FXML
    private void showCustomers() {
        loadView("customers-view.fxml");
        setActiveButton(btnCustomers);
    }

    @FXML
    private void showBookings() {
        loadView("bookings-view.fxml");
        setActiveButton(btnBookings);
    }

    @FXML
    private void showBilling() {
        loadView("billing-view.fxml");
        setActiveButton(btnBilling);
    }

    private void loadView(String fxmlFile) {
        try {
            Node content = FXMLLoader.load(getClass().getResource("/com/hms/view/" + fxmlFile));
            mainBorderPane.setCenter(content);
        } catch (Exception e) {
            Throwable root = e.getCause() != null ? e.getCause() : e;
            AlertUtil.showError("Load Error", "Could not load screen: " + fxmlFile + "\n" + root.getMessage());
            e.printStackTrace();
        }
    }

    private void setActiveButton(Button activeButton) {
        btnDashboard.getStyleClass().remove("active-nav");
        btnRooms.getStyleClass().remove("active-nav");
        btnCustomers.getStyleClass().remove("active-nav");
        btnBookings.getStyleClass().remove("active-nav");
        btnBilling.getStyleClass().remove("active-nav");
        activeButton.getStyleClass().add("active-nav");
    }
}
