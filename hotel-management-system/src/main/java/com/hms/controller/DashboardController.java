package com.hms.controller;

import com.hms.dao.BookingDAO;
import com.hms.dao.CustomerDAO;
import com.hms.dao.PaymentDAO;
import com.hms.dao.RoomDAO;
import com.hms.model.Room;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.util.List;

public class DashboardController {

    private final RoomDAO roomDAO = new RoomDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final PaymentDAO paymentDAO = new PaymentDAO();

    @FXML
    private Label lblTotalRooms;

    @FXML
    private Label lblAvailableRooms;

    @FXML
    private Label lblTotalCustomers;

    @FXML
    private Label lblTotalBookings;

    @FXML
    private Label lblPendingPayments;

    @FXML
    private void initialize() {
        refreshStats();
    }

    @FXML
    private void refreshStats() {
        List<Room> rooms = roomDAO.getAllRooms();
        long availableRooms = rooms.stream()
                .filter(room -> "Available".equalsIgnoreCase(room.getStatus()))
                .count();

        lblTotalRooms.setText(String.valueOf(rooms.size()));
        lblAvailableRooms.setText(String.valueOf(availableRooms));
        lblTotalCustomers.setText(String.valueOf(customerDAO.getAllCustomers().size()));
        lblTotalBookings.setText(String.valueOf(bookingDAO.getAllBookings().size()));
        lblPendingPayments.setText(String.valueOf(paymentDAO.countPendingPayments()));
    }
}
