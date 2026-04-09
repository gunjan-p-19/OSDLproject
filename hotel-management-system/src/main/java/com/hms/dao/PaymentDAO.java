package com.hms.dao;

import com.hms.db.DBConnection;
import com.hms.model.BillingRecord;
import com.hms.model.Payment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAO {

    public List<BillingRecord> getBillingRecords() {
        String sql = "SELECT b.id AS booking_id, c.name AS customer_name, r.type AS room_type, " +
                "b.check_in, b.check_out, GREATEST(DATEDIFF(b.check_out, b.check_in), 1) AS days, " +
                "(GREATEST(DATEDIFF(b.check_out, b.check_in), 1) * r.price) AS amount, " +
                "COALESCE(p.status, 'Pending') AS payment_status " +
                "FROM bookings b " +
                "JOIN customers c ON c.id = b.customer_id " +
                "JOIN rooms r ON r.id = b.room_id " +
                "LEFT JOIN payments p ON p.booking_id = b.id " +
                "ORDER BY b.id DESC";

        List<BillingRecord> records = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                records.add(new BillingRecord(
                        resultSet.getInt("booking_id"),
                        resultSet.getString("customer_name"),
                        resultSet.getString("room_type"),
                        resultSet.getDate("check_in").toLocalDate(),
                        resultSet.getDate("check_out").toLocalDate(),
                        resultSet.getLong("days"),
                        resultSet.getDouble("amount"),
                        resultSet.getString("payment_status")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch billing records", e);
        }

        return records;
    }

    public synchronized boolean saveOrUpdatePayment(Payment payment) {
        String upsertSql = "INSERT INTO payments (booking_id, amount, status) VALUES (?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE amount = VALUES(amount), status = VALUES(status)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(upsertSql)) {

            statement.setInt(1, payment.getBookingId());
            statement.setDouble(2, payment.getAmount());
            statement.setString(3, payment.getStatus());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save payment", e);
        }
    }

    public int countPendingPayments() {
        String sql = "SELECT COUNT(*) FROM bookings b LEFT JOIN payments p ON p.booking_id = b.id " +
                "WHERE COALESCE(p.status, 'Pending') = 'Pending'";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count pending payments", e);
        }
    }

    public boolean isBookingPaid(int bookingId) {
        String sql = "SELECT COALESCE(MAX(CASE WHEN status = 'Paid' THEN 1 ELSE 0 END), 0) " +
                "FROM payments WHERE booking_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, bookingId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) == 1;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check payment status", e);
        }
    }

}
