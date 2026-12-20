package services;

import database.DatabaseConnection;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import models.Role;
import utils.PasswordUtil;

public final class AuthService {

    private AuthService() {}

    // A problem we can show to the user as-is.
    public static class AuthException extends Exception {
        public AuthException(String message) { super(message); }
    }

    public record LoginResult(int id, String displayName) {}

    private static final String NO_DB =
            "Cannot reach the database. Make sure PostgreSQL is running.";
    // ---------- USERNAME VALIDATION ----------
private static void validateUsername(String username)
        throws AuthException {

    if (username == null || !username.matches("[a-z0-9._]{3,30}")) {
        throw new AuthException(
                "Username must contain only lowercase letters (a-z), "
                + "numbers, dots or underscores. "
                + "Length must be between 3 and 30 characters."
        );
    }
}

    // ---------- LOGIN ----------
    public static LoginResult login(Role role, String username, String password)
            throws AuthException {
                if (role == Role.PATIENT || role == Role.DOCTOR) {
    validateUsername(username);
}

       String sql = switch (role) {
    case ADMIN -> "SELECT id, username AS display_name, password_hash "
            + "FROM admins WHERE LOWER(username) = LOWER(?)";

    case PATIENT -> "SELECT id, name AS display_name, password_hash "
            + "FROM patients WHERE username = ?";

    case DOCTOR -> "SELECT id, name AS display_name, password_hash "
            + "FROM doctors WHERE username = ?";
};
        try (Connection c = DatabaseConnection.open();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && PasswordUtil.verify(password, rs.getString("password_hash"))) {
                    return new LoginResult(rs.getInt("id"), rs.getString("display_name"));
                }
            }
        } catch (IOException | SQLException e) {
            System.err.println("Login database error: " + e.getMessage());
            throw new AuthException(NO_DB);
        }
        // Same message for "no such user" and "wrong password" on purpose.
        throw new AuthException("Invalid username or password.");
    }

    // ---------- SIGN UP ----------
    public static int signUpPatient(String name, int age, String gender, String contact,
                                    String disease, String username, String password)
            throws AuthException {
                validateUsername(username);

        String sql = "INSERT INTO patients (name, age, gender, disease, contact, "
                + "username, password_hash, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 'SELF') RETURNING id";
        String hash = PasswordUtil.hash(password);

        try (Connection c = DatabaseConnection.open();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, age);
            ps.setString(3, gender);
            ps.setString(4, disease);
            ps.setString(5, contact);
            ps.setString(6, username);
            ps.setString(7, hash);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw translate(e);
        } catch (IOException e) {
            throw new AuthException(NO_DB);
        }
    }

    public static int signUpDoctor(String name, int experience, String gender, String contact,
                                   String specialization, String username, String password)
            throws AuthException {
                validateUsername(username);

        String sql = "INSERT INTO doctors (name, experience, gender, specialization, contact, "
                + "username, password_hash, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 'SELF') RETURNING id";
        String hash = PasswordUtil.hash(password);

        try (Connection c = DatabaseConnection.open();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, experience);
            ps.setString(3, gender);
            ps.setString(4, specialization);
            ps.setString(5, contact);
            ps.setString(6, username);
            ps.setString(7, hash);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw translate(e);
        } catch (IOException e) {
            throw new AuthException(NO_DB);
        }
    }

    // 23505 = "unique violation": the DATABASE says this username already exists.
    private static AuthException translate(SQLException e) {
        if ("23505".equals(e.getSQLState())) {
            return new AuthException("That username is already taken. Please choose another one.");
        }
        System.err.println("Sign-up database error: " + e.getMessage());
        return new AuthException("Could not create the account. Please try again.");
    }
}
