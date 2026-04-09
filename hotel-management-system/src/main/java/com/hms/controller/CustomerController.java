package com.hms.controller;

import com.hms.dao.CustomerDAO;
import com.hms.model.Customer;
import com.hms.util.AlertUtil;
import com.hms.util.ValidationUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

public class CustomerController {

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final ObservableList<Customer> customerData = FXCollections.observableArrayList();
    private FilteredList<Customer> filteredCustomers;

    @FXML
    private TableView<Customer> customerTable;

    @FXML
    private TableColumn<Customer, Integer> colCustomerId;

    @FXML
    private TableColumn<Customer, String> colName;

    @FXML
    private TableColumn<Customer, String> colPhone;

    @FXML
    private TableColumn<Customer, String> colEmail;

    @FXML
    private TextField txtCustomerId;

    @FXML
    private TextField txtName;

    @FXML
    private TextField txtPhone;

    @FXML
    private TextField txtEmail;

    @FXML
    private TextField txtSearch;

    @FXML
    private void initialize() {
        colCustomerId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));

        loadCustomers();

        customerTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> populateForm(selected));

        filteredCustomers = new FilteredList<>(customerData, customer -> true);
        customerTable.setItems(filteredCustomers);

        txtSearch.textProperty().addListener((obs, oldValue, keyword) -> {
            String search = keyword == null ? "" : keyword.trim().toLowerCase();
            filteredCustomers.setPredicate(customer ->
                    search.isEmpty()
                            || String.valueOf(customer.getId()).contains(search)
                            || customer.getName().toLowerCase().contains(search)
                            || customer.getPhone().toLowerCase().contains(search)
                            || customer.getEmail().toLowerCase().contains(search)
            );
        });
    }

    @FXML
    private void addCustomer() {
        if (!isValidInput()) {
            return;
        }

        Customer customer = new Customer(0,
                txtName.getText().trim(),
                txtPhone.getText().trim(),
                txtEmail.getText().trim());

        if (customerDAO.addCustomer(customer)) {
            AlertUtil.showInfo("Success", "Customer added successfully.");
            loadCustomers();
            clearForm();
        }
    }

    @FXML
    private void updateCustomer() {
        Customer selected = customerTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a customer to update.");
            return;
        }

        if (!isValidInput()) {
            return;
        }

        Customer customer = new Customer(selected.getId(),
                txtName.getText().trim(),
                txtPhone.getText().trim(),
                txtEmail.getText().trim());

        if (customerDAO.updateCustomer(customer)) {
            AlertUtil.showInfo("Success", "Customer updated successfully.");
            loadCustomers();
            clearForm();
        }
    }

    @FXML
    private void deleteCustomer() {
        Customer selected = customerTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a customer to delete.");
            return;
        }

        if (customerDAO.deleteCustomer(selected.getId())) {
            AlertUtil.showInfo("Success", "Customer deleted successfully.");
            loadCustomers();
            clearForm();
        }
    }

    @FXML
    private void clearForm() {
        txtCustomerId.clear();
        txtName.clear();
        txtPhone.clear();
        txtEmail.clear();
        customerTable.getSelectionModel().clearSelection();
    }

    private void loadCustomers() {
        customerData.setAll(customerDAO.getAllCustomers());
    }

    private void populateForm(Customer customer) {
        if (customer == null) {
            return;
        }

        txtCustomerId.setText(String.valueOf(customer.getId()));
        txtName.setText(customer.getName());
        txtPhone.setText(customer.getPhone());
        txtEmail.setText(customer.getEmail());
    }

    private boolean isValidInput() {
        if (txtName.getText() == null || txtName.getText().trim().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Customer name is required.");
            return false;
        }

        if (!ValidationUtil.isValidPhone(txtPhone.getText())) {
            AlertUtil.showWarning("Validation Error", "Phone must contain 7 to 15 digits.");
            return false;
        }

        if (!ValidationUtil.isValidEmail(txtEmail.getText())) {
            AlertUtil.showWarning("Validation Error", "Enter a valid email address.");
            return false;
        }

        return true;
    }
}
