package com.hms.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void initializeSchema() {
        String schemaSql = readSchemaFile();
        String[] statements = schemaSql.split(";");

        try (Connection connection = DBConnection.getConnection();
             Statement statement = connection.createStatement()) {

            for (String sql : statements) {
                String trimmed = sql.trim();
                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }

            applyCompatibilityMigrations(statement);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database schema: " + e.getMessage(), e);
        }
    }

    private static void applyCompatibilityMigrations(Statement statement) {
        // Keep existing databases compatible when constraints evolve.
        try {
            statement.execute("ALTER TABLE bookings DROP CHECK chk_booking_dates");
        } catch (SQLException ignored) {
            // Ignore when constraint doesn't exist or DB version handles checks differently.
        }
        try {
            statement.execute("ALTER TABLE bookings DROP CONSTRAINT chk_booking_dates");
        } catch (SQLException ignored) {
            // Some MySQL variants accept DROP CONSTRAINT syntax instead.
        }
        try {
            statement.execute("ALTER TABLE bookings ADD CONSTRAINT chk_booking_dates CHECK (check_out >= check_in)");
        } catch (SQLException ignored) {
            // Ignore when already present.
        }
    }

    private static String readSchemaFile() {
        InputStream input = DatabaseInitializer.class.getResourceAsStream("/sql/schema.sql");
        if (input == null) {
            throw new IllegalStateException("schema.sql not found in resources/sql");
        }

        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read schema.sql", e);
        }
        return builder.toString();
    }
}
