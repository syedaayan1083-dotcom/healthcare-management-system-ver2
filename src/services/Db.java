package services;

import database.DatabaseConnection;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

// Small shared helpers for the service classes.
final class Db {

    static final String NO_DB = "Cannot reach the database. Make sure PostgreSQL is running.";

    private Db() {}

    static Connection open() throws DataException {
        try {
            return DatabaseConnection.open();
        } catch (IOException | SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
            throw new DataException(NO_DB);
        }
    }

    static DataException fail(SQLException e) {
        System.err.println("Database error: " + e.getMessage());
        return new DataException("A database error occurred. Please try again.");
    }

    static boolean isUniqueViolation(SQLException e) {
        return "23505".equals(e.getSQLState());
    }

    // 23503 = "foreign key violation": e.g. the doctor (or the patient) was deleted a moment ago.
    static boolean isForeignKeyViolation(SQLException e) {
        return "23503".equals(e.getSQLState());
    }
}
