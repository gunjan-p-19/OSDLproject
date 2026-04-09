package com.hms.dao;

import com.hms.db.DBConnection;
import com.hms.model.Booking;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    public List<Booking> getAllBookings() {
        String sql = "SELECT b.id, b.room_id, b.customer_id, b.check_in, b.check_out, " +
                "c.name AS customer_name, r.type AS room_type, r.price AS room_price " +
                "FROM bookings b " +
                "JOIN customers c ON c.id = b.customer_id " +
                "JOIN rooms r ON r.id = b.room_id ORDER BY b.id DESC";

        List<Booking> bookings = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                bookings.add(mapJoinedRow(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch bookings", e);
        }

        return bookings;
    }

    public synchronized boolean addBooking(Booking booking) {
        String sql = "INSERT INTO bookings (room_id, customer_id, check_in, check_out) VALUES (?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            int previousIsolation = connection.getTransactionIsolation();

            try {
                connection.setAutoCommit(false);
                connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);

                // DB synchronization
                // for the same room are serialized across concurrent users/sessions.
                lockRoomForUpdate(connection, booking.getRoomId());

                if (!isRoomAvailable(connection, booking.getRoomId(), booking.getCheckIn(), booking.getCheckOut())) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setInt(1, booking.getRoomId());
                    statement.setInt(2, booking.getCustomerId());
                    statement.setDate(3, Date.valueOf(booking.getCheckIn()));
                    statement.setDate(4, Date.valueOf(booking.getCheckOut()));
                    boolean inserted = statement.executeUpdate() > 0;
                    connection.commit();
                    return inserted;
                }
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }
                throw new RuntimeException("Failed to add booking", e);
            } finally {
                try {
                    connection.setAutoCommit(previousAutoCommit);
                    connection.setTransactionIsolation(previousIsolation);
                } catch (SQLException ignored) {
                
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add booking", e);
        }
    }

    public synchronized boolean deleteBooking(int bookingId) {
        String sql = "DELETE FROM bookings WHERE id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, bookingId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete booking", e);
        }
    }

    public synchronized boolean instantCheckout(int bookingId, java.time.LocalDate checkoutDate) {
        String sql = "DELETE FROM bookings " +
                "WHERE id = ? AND ? >= check_in AND ? <= check_out";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, bookingId);
            statement.setDate(2, Date.valueOf(checkoutDate));
            statement.setDate(3, Date.valueOf(checkoutDate));
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to perform instant checkout", e);
        }
    }

    public boolean isRoomAvailable(int roomId, java.time.LocalDate checkIn, java.time.LocalDate checkOut) {
        try (Connection connection = DBConnection.getConnection()) {
            return isRoomAvailable(connection, roomId, checkIn, checkOut);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check room availability", e);
        }
    }

    private boolean isRoomAvailable(Connection connection, int roomId, java.time.LocalDate checkIn, java.time.LocalDate checkOut)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM bookings WHERE room_id = ? " +
                "AND (? < CASE WHEN check_out = check_in THEN DATE_ADD(check_out, INTERVAL 1 DAY) ELSE check_out END " +
                "AND ? > check_in)";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            java.time.LocalDate effectiveCheckOut = checkOut.equals(checkIn) ? checkOut.plusDays(1) : checkOut;
            statement.setInt(1, roomId);
            statement.setDate(2, Date.valueOf(checkIn));
            statement.setDate(3, Date.valueOf(effectiveCheckOut));

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) == 0;
                }
            }
        }

        return false;
    }

    private void lockRoomForUpdate(Connection connection, int roomId) throws SQLException {
        String lockSql = "SELECT id FROM rooms WHERE id = ? FOR UPDATE";
        try (PreparedStatement lockStatement = connection.prepareStatement(lockSql)) {
            lockStatement.setInt(1, roomId);
            try (ResultSet ignored = lockStatement.executeQuery()) {
    
            }
        }
    }

    public synchronized boolean hasAnyBookingForRoom(int roomId) {
        String sql = "SELECT COUNT(*) FROM bookings WHERE room_id = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, roomId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check room bookings", e);
        }
    }

    private Booking mapJoinedRow(ResultSet resultSet) throws SQLException {
        Booking booking = new Booking(
                resultSet.getInt("id"),
                resultSet.getInt("room_id"),
                resultSet.getInt("customer_id"),
                resultSet.getDate("check_in").toLocalDate(),
                resultSet.getDate("check_out").toLocalDate()
        );
        booking.setCustomerName(resultSet.getString("customer_name"));
        booking.setRoomType(resultSet.getString("room_type"));
        booking.setRoomPrice(resultSet.getDouble("room_price"));

        return booking;
    }
}
