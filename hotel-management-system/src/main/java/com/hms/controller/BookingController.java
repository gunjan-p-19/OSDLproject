package com.hms.controller;

import com.hms.dao.BookingDAO;
import com.hms.dao.CustomerDAO;
import com.hms.dao.PaymentDAO;
import com.hms.dao.RoomDAO;
import com.hms.model.Booking;
import com.hms.model.Customer;
import com.hms.model.Room;
import com.hms.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.DateCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;

public class BookingController {

    private final BookingDAO bookingDAO = new BookingDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final RoomDAO roomDAO = new RoomDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    private final ObservableList<Booking> bookingData = FXCollections.observableArrayList();

    @FXML
    private ComboBox<Customer> cmbCustomer;

    @FXML
    private ComboBox<Room> cmbRoom;

    @FXML
    private DatePicker dpCheckIn;

    @FXML
    private DatePicker dpCheckOut;

    @FXML
    private TableView<Booking> bookingTable;

    @FXML
    private TableColumn<Booking, Integer> colBookingId;

    @FXML
    private TableColumn<Booking, String> colCustomer;

    @FXML
    private TableColumn<Booking, String> colRoom;

    @FXML
    private TableColumn<Booking, Integer> colRoomId;

    @FXML
    private TableColumn<Booking, LocalDate> colCheckIn;

    @FXML
    private TableColumn<Booking, LocalDate> colCheckOut;

    @FXML
    private TableColumn<Booking, Double> colPrice;

    @FXML
    private void initialize() {
        colBookingId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        colRoom.setCellValueFactory(new PropertyValueFactory<>("roomType"));
        colRoomId.setCellValueFactory(new PropertyValueFactory<>("roomId"));
        colCheckIn.setCellValueFactory(new PropertyValueFactory<>("checkIn"));
        colCheckOut.setCellValueFactory(new PropertyValueFactory<>("checkOut"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("roomPrice"));

        bookingTable.setItems(bookingData);

        cmbCustomer.setItems(FXCollections.observableArrayList(customerDAO.getAllCustomers()));
        dpCheckIn.setValue(LocalDate.now());
        dpCheckOut.setValue(LocalDate.now());

        // Prevent selecting past check-in dates.
        dpCheckIn.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isBefore(LocalDate.now()));
            }
        });

        // Checkout can be same day or after check-in.
        dpCheckOut.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                LocalDate checkIn = dpCheckIn.getValue();
                if (checkIn == null) {
                    setDisable(empty);
                    return;
                }
                setDisable(empty || date.isBefore(checkIn));
            }
        });

        dpCheckIn.valueProperty().addListener((obs, oldDate, newDate) -> {
            if (newDate != null && (dpCheckOut.getValue() == null || dpCheckOut.getValue().isBefore(newDate))) {
                dpCheckOut.setValue(newDate);
            }
            loadAvailableRooms();
        });
        dpCheckOut.valueProperty().addListener((obs, oldDate, newDate) -> loadAvailableRooms());

        loadAvailableRooms();
        loadBookings();
    }

    @FXML
    private void createBooking() {
        Customer customer = cmbCustomer.getValue();
        Room room = cmbRoom.getValue();
        LocalDate checkIn = dpCheckIn.getValue();
        LocalDate checkOut = dpCheckOut.getValue();

        if (customer == null || room == null || checkIn == null || checkOut == null) {
            AlertUtil.showWarning("Validation Error", "Select customer, room, and valid dates.");
            return;
        }

        if (checkOut.isBefore(checkIn)) {
            AlertUtil.showWarning("Validation Error", "Check-out date cannot be before check-in date.");
            return;
        }

        if (checkIn.isBefore(LocalDate.now())) {
            AlertUtil.showWarning("Validation Error", "Check-in date cannot be in the past.");
            return;
        }

        Booking booking = new Booking(0, room.getId(), customer.getId(), checkIn, checkOut);
        boolean created = bookingDAO.addBooking(booking);

        if (!created) {
            AlertUtil.showError("Booking Failed", "The selected room is already booked for this date range.");
            loadAvailableRooms();
            return;
        }

        AlertUtil.showInfo("Success", "Booking created successfully.");
        clearForm();
        loadBookings();
        loadAvailableRooms();
    }

    @FXML
    private void deleteBooking() {
        Booking selected = bookingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a booking to delete.");
            return;
        }

        if (bookingDAO.deleteBooking(selected.getId())) {
            AlertUtil.showInfo("Success", "Booking deleted successfully.");
            loadBookings();
            loadAvailableRooms();
        }
    }

    @FXML
    private void instantCheckout() {
        Booking selected = bookingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("No Selection", "Select a booking to instant checkout.");
            return;
        }

        LocalDate today = LocalDate.now();
        if (today.isBefore(selected.getCheckIn())) {
            AlertUtil.showWarning("Invalid Checkout", "Booking has not started yet.");
            return;
        }

        if (today.isAfter(selected.getCheckOut())) {
            AlertUtil.showWarning("Invalid Checkout", "This booking is already checked out.");
            return;
        }

        if (!paymentDAO.isBookingPaid(selected.getId())) {
            AlertUtil.showWarning("Payment Pending", "This booking has unpaid bill. Please mark payment as Paid before instant checkout.");
            return;
        }

        if (bookingDAO.instantCheckout(selected.getId(), today)) {
            AlertUtil.showInfo("Success", "Instant checkout completed. Room availability updated.");
            loadBookings();
            loadAvailableRooms();
        } else {
            AlertUtil.showWarning("Checkout Failed", "Could not perform instant checkout for the selected booking.");
        }
    }

    @FXML
    private void clearForm() {
        cmbCustomer.getSelectionModel().clearSelection();
        cmbRoom.getSelectionModel().clearSelection();
        dpCheckIn.setValue(LocalDate.now());
        dpCheckOut.setValue(LocalDate.now());
    }

    private void loadBookings() {
        bookingData.setAll(bookingDAO.getAllBookings());
    }

    private void loadAvailableRooms() {
        LocalDate checkIn = dpCheckIn.getValue();
        LocalDate checkOut = dpCheckOut.getValue();

        if (checkIn == null) {
            cmbRoom.setItems(FXCollections.observableArrayList());
            return;
        }

        if (checkOut == null || checkOut.isBefore(checkIn)) {
            dpCheckOut.setValue(checkIn);
            checkOut = dpCheckOut.getValue();
        }

        if (checkOut == null || checkOut.isBefore(checkIn)) {
            cmbRoom.setItems(FXCollections.observableArrayList());
            return;
        }

        cmbRoom.setItems(FXCollections.observableArrayList(roomDAO.getAvailableRoomsByDate(checkIn, checkOut)));
    }
}
