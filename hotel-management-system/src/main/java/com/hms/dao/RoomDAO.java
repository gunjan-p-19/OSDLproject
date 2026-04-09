package com.hms.dao;

import com.hms.db.DBConnection;
import com.hms.model.Room;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RoomDAO {

    public List<Room> getAllRooms() {
        String sql = "SELECT id, type, price, status FROM rooms ORDER BY id";
        List<Room> rooms = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                rooms.add(mapRow(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch rooms", e);
        }
        return rooms;
    }

    public List<Room> searchRooms(String keyword) {
        String sql = "SELECT id, type, price, status FROM rooms " +
                "WHERE CAST(id AS CHAR) LIKE ? OR type LIKE ? OR status LIKE ? ORDER BY id";
        List<Room> rooms = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String pattern = "%" + keyword + "%";
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    rooms.add(mapRow(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search rooms", e);
        }
        return rooms;
    }

    public boolean addRoom(Room room) {
        String sql = "INSERT INTO rooms (type, price, status) VALUES (?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, room.getType());
            statement.setDouble(2, room.getPrice());
            statement.setString(3, room.getStatus());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to add room", e);
        }
    }

    public boolean updateRoom(Room room) {
        String sql = "UPDATE rooms SET type = ?, price = ?, status = ? WHERE id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, room.getType());
            statement.setDouble(2, room.getPrice());
            statement.setString(3, room.getStatus());
            statement.setInt(4, room.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update room", e);
        }
    }

    public boolean deleteRoom(int roomId) {
        String sql = "DELETE FROM rooms WHERE id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, roomId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete room. Ensure no booking references this room.", e);
        }
    }

    public List<Room> getAvailableRoomsByDate(java.time.LocalDate checkIn, java.time.LocalDate checkOut) {
        String sql = "SELECT r.id, r.type, r.price, r.status FROM rooms r " +
                "WHERE r.status <> 'Maintenance' AND NOT EXISTS (" +
                "SELECT 1 FROM bookings b WHERE b.room_id = r.id " +
                "AND (? < CASE WHEN b.check_out = b.check_in THEN DATE_ADD(b.check_out, INTERVAL 1 DAY) ELSE b.check_out END " +
                "AND ? > b.check_in)) ORDER BY r.id";

        List<Room> rooms = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            java.time.LocalDate effectiveCheckOut = checkOut.equals(checkIn) ? checkOut.plusDays(1) : checkOut;
            statement.setDate(1, Date.valueOf(checkIn));
            statement.setDate(2, Date.valueOf(effectiveCheckOut));

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    rooms.add(mapRow(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch available rooms", e);
        }

        return rooms;
    }

    public boolean updateRoomStatus(int roomId, String status) {
        String sql = "UPDATE rooms SET status = ? WHERE id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status);
            statement.setInt(2, roomId);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update room status", e);
        }
    }

    private Room mapRow(ResultSet resultSet) throws SQLException {
        return new Room(
                resultSet.getInt("id"),
                resultSet.getString("type"),
                resultSet.getDouble("price"),
                resultSet.getString("status")
        );
    }
}
