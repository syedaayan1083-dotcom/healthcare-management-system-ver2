package database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import utils.PasswordUtil;

// Creates the one Admin account the first time the app runs.
// Change DEFAULT_USERNAME / DEFAULT_PASSWORD below BEFORE the first run if you want different ones.
public final class AdminSeeder {

    private static final String DEFAULT_USERNAME = "admin";
    private static final String DEFAULT_PASSWORD = "1234";

    private AdminSeeder() {}

    public static void seedIfEmpty() throws Exception {
        boolean empty;
        try (Connection c = DatabaseConnection.open();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM admins")) {
            rs.next();
            empty = rs.getInt(1) == 0;
        }
        if (!empty) return;

        try (Connection c = DatabaseConnection.open();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO admins (username, password_hash) VALUES (?, ?)")) {
            ps.setString(1, DEFAULT_USERNAME);
            ps.setString(2, PasswordUtil.hash(DEFAULT_PASSWORD));
            ps.executeUpdate();
        }
    }
}
