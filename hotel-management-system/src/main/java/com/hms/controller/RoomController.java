package com.hms.controller;

import com.hms.dao.RoomDAO;
import com.hms.model.Room;
import com.hms.util.AlertUtil;
import com.hms.util.ValidationUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

public class RoomController {

    private final RoomDAO roomDAO = new RoomDAO();
    private final ObservableList<Room> roomData = FXCollections.observableArrayList();
    private FilteredList<Room> filteredRooms;

    @FXML
    private TableView<Room> roomTable;

    @FXML
    private TableColumn<Room, Integer> colRoomId;

    @FXML
    private TableColumn<Room, String> colType;

    @FXML
    private TableColumn<Room, Double> colPrice;

    @FXML
    private TableColumn<Room, String> colStatus;

    @FXML
    private TextField txtRoomId;

    @FXML
    private TextField txtType;

    @FXML
    private TextField txtPrice;

    @FXML
    private ComboBox<String> cmbStatus;

    @FXML
    private TextField txtSearch;

    @FXML
    private void initialize() {
        configureTable();
        cmbStatus.setItems(FXCollections.observableArrayList("Available", "Maintenance"));

        loadRooms();
        roomTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, selected) -> populateForm(selected));

        filteredRooms = new FilteredList<>(roomData, room -> true);
        roomTable.setItems(filteredRooms);

        txtSearch.textProperty().addListener((obs, oldValue, keyword) -> {
            String search = keyword == null ? "" : keyword.trim().toLowerCase();
            filteredRooms.setPredicate(room ->
                    search.isEmpty()
                            || String.valueOf(room.getId()).contains(search)
                            || room.getType().toLowerCase().contains(search)
                            || room.getStatus().toLowerCase().contains(search)
            );
        });
    }

    @FXML
    private void addRoom() {
        if (!isValidInput()) {
            return;
        }

        Room room = new Room(0, txtType.getText().trim(), Double.parseDouble(txtPrice.getText().trim()), cmbStatus.getValue());
        if (roomDAO.addRoom(room)) {
            AlertUtil.showInfo("Success", "Room added successfully.");
            loadRooms();
            clearForm();
        }
    }

    @FXML
    private void updateRoom() {
        Room selected = roomTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a room to update.");
            return;
        }

        if (!isValidInput()) {
            return;
        }

        Room room = new Room(selected.getId(), txtType.getText().trim(), Double.parseDouble(txtPrice.getText().trim()), cmbStatus.getValue());
        if (roomDAO.updateRoom(room)) {
            AlertUtil.showInfo("Success", "Room updated successfully.");
            loadRooms();
            clearForm();
        }
    }

    @FXML
    private void deleteRoom() {
        Room selected = roomTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a room to delete.");
            return;
        }

        if (roomDAO.deleteRoom(selected.getId())) {
            AlertUtil.showInfo("Success", "Room deleted successfully.");
            loadRooms();
            clearForm();
        }
    }

    @FXML
    private void clearForm() {
        txtRoomId.clear();
        txtType.clear();
        txtPrice.clear();
        cmbStatus.getSelectionModel().clearSelection();
        roomTable.getSelectionModel().clearSelection();
    }

    private void configureTable() {
        colRoomId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    getStyleClass().removeAll("status-available", "status-booked", "status-maintenance");
                    return;
                }

                setText(status);
                getStyleClass().removeAll("status-available", "status-booked", "status-maintenance");
                if ("Available".equalsIgnoreCase(status)) {
                    getStyleClass().add("status-available");
                } else if ("Booked".equalsIgnoreCase(status)) {
                    getStyleClass().add("status-booked");
                } else {
                    getStyleClass().add("status-maintenance");
                }
            }
        });
    }

    private void loadRooms() {
        roomData.setAll(roomDAO.getAllRooms());
    }

    private void populateForm(Room room) {
        if (room == null) {
            return;
        }

        txtRoomId.setText(String.valueOf(room.getId()));
        txtType.setText(room.getType());
        txtPrice.setText(String.valueOf(room.getPrice()));
        cmbStatus.setValue(room.getStatus());
    }

    private boolean isValidInput() {
        if (txtType.getText() == null || txtType.getText().trim().isEmpty()) {
            AlertUtil.showWarning("Validation Error", "Room type is required.");
            return false;
        }

        if (!ValidationUtil.isPositivePrice(txtPrice.getText())) {
            AlertUtil.showWarning("Validation Error", "Price must be a positive number.");
            return false;
        }

        if (cmbStatus.getValue() == null) {
            AlertUtil.showWarning("Validation Error", "Select room status.");
            return false;
        }

        return true;
    }
}
