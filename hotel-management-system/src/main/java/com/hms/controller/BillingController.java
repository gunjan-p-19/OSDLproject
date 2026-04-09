package com.hms.controller;

import com.hms.dao.PaymentDAO;
import com.hms.model.BillingRecord;
import com.hms.model.Payment;
import com.hms.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BillingController {

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final ObservableList<BillingRecord> billingData = FXCollections.observableArrayList();
    private FilteredList<BillingRecord> filteredList;

    @FXML
    private TableView<BillingRecord> billingTable;

    @FXML
    private TableColumn<BillingRecord, Integer> colBookingId;

    @FXML
    private TableColumn<BillingRecord, String> colCustomer;

    @FXML
    private TableColumn<BillingRecord, String> colRoom;

    @FXML
    private TableColumn<BillingRecord, Long> colDays;

    @FXML
    private TableColumn<BillingRecord, Double> colAmount;

    @FXML
    private TableColumn<BillingRecord, String> colPaymentStatus;

    @FXML
    private ComboBox<String> cmbPaymentStatus;

    @FXML
    private Label lblSelectedBooking;

    @FXML
    private Label lblBillAmount;

    @FXML
    private Label lblTotalRevenue;

    @FXML
    private Label lblPendingBills;

    @FXML
    private TextField txtSearch;

    @FXML
    private void initialize() {
        colBookingId.setCellValueFactory(new PropertyValueFactory<>("bookingId"));
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colRoom.setCellValueFactory(new PropertyValueFactory<>("roomType"));
        colDays.setCellValueFactory(new PropertyValueFactory<>("days"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colPaymentStatus.setCellValueFactory(new PropertyValueFactory<>("paymentStatus"));

        cmbPaymentStatus.setItems(FXCollections.observableArrayList("Pending", "Paid"));
        cmbPaymentStatus.setValue("Pending");

        filteredList = new FilteredList<>(billingData, bill -> true);
        billingTable.setItems(filteredList);

        billingTable.getSelectionModel().selectedItemProperty().addListener((obs, oldRecord, selected) -> {
            if (selected != null) {
                lblSelectedBooking.setText("#" + selected.getBookingId());
                lblBillAmount.setText(String.format("₹%.2f", selected.getAmount()));
                cmbPaymentStatus.setValue(selected.getPaymentStatus());
            }
        });

        txtSearch.textProperty().addListener((obs, oldValue, keyword) -> {
            String search = keyword == null ? "" : keyword.trim().toLowerCase();
            filteredList.setPredicate(record ->
                    search.isEmpty()
                            || String.valueOf(record.getBookingId()).contains(search)
                            || record.getCustomerName().toLowerCase().contains(search)
                            || record.getRoomType().toLowerCase().contains(search)
                            || record.getPaymentStatus().toLowerCase().contains(search)
            );
        });

        try {
            loadBillingData();
        } catch (RuntimeException e) {
            AlertUtil.showError("Billing Error", "Unable to load billing data.\n" + e.getMessage());
        }
    }

    @FXML
    private void savePaymentStatus() {
        BillingRecord selected = billingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a bill record first.");
            return;
        }

        try {
            Payment payment = new Payment(0, selected.getBookingId(), selected.getAmount(), cmbPaymentStatus.getValue());
            if (paymentDAO.saveOrUpdatePayment(payment)) {
                AlertUtil.showInfo("Success", "Payment status updated.");
                loadBillingData();
            }
        } catch (RuntimeException e) {
            AlertUtil.showError("Billing Error", "Failed to save payment status.\n" + e.getMessage());
        }
    }

    @FXML
    private void generateReceipt() {
        BillingRecord selected = billingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a bill record to generate a receipt.");
            return;
        }

        Path outputDirectory = Path.of(System.getProperty("user.home"), "HotelReceipts");
        Path receiptPath = outputDirectory.resolve("receipt_booking_" + selected.getBookingId() + ".txt");

        String receipt = buildReceiptContent(selected);

        try {
            Files.createDirectories(outputDirectory);
            Files.writeString(receiptPath, receipt);
            AlertUtil.showInfo("Receipt Generated", "Receipt saved at: " + receiptPath);
        } catch (IOException e) {
            AlertUtil.showError("File Error", "Failed to generate receipt file.");
        }
    }

    private void loadBillingData() {
        billingData.setAll(paymentDAO.getBillingRecords());

        double paidRevenue = billingData.stream()
                .filter(record -> "Paid".equalsIgnoreCase(record.getPaymentStatus()))
                .mapToDouble(BillingRecord::getAmount)
                .sum();

        long pendingCount = billingData.stream()
                .filter(record -> "Pending".equalsIgnoreCase(record.getPaymentStatus()))
                .count();

        lblTotalRevenue.setText(String.format("₹%.2f", paidRevenue));
        lblPendingBills.setText(String.valueOf(pendingCount));

        lblSelectedBooking.setText("-");
        lblBillAmount.setText("₹0.00");
    }

    private String buildReceiptContent(BillingRecord record) {
        return "Hotel Management System Receipt\n" +
                "Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "\n\n" +
                "Booking ID: " + record.getBookingId() + "\n" +
                "Customer: " + record.getCustomerName() + "\n" +
                "Room Type: " + record.getRoomType() + "\n" +
                "Check-in: " + record.getCheckIn() + "\n" +
                "Check-out: " + record.getCheckOut() + "\n" +
                "Total Days: " + record.getDays() + "\n" +
                "Amount: ₹" + String.format("%.2f", record.getAmount()) + "\n" +
                "Payment Status: " + record.getPaymentStatus() + "\n";
    }
}
