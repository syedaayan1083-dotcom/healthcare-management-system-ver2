package database;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private DatabaseConnection() {}

    // Opens a NEW connection every time it is called.
    // Always use it like:  try (Connection c = DatabaseConnection.open()) { ... }
    // so Java closes it automatically.
    public static Connection open() throws IOException, SQLException {
        Properties env = new Properties();
        try (FileInputStream in = new FileInputStream(".env")) {
            env.load(in);
        }
        return DriverManager.getConnection(
                env.getProperty("DB_URL"),
                env.getProperty("DB_USER"),
                env.getProperty("DB_PASSWORD"));
    }
}
