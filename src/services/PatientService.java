package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.Choice;
import models.PatientProfile;
import models.PatientStats;
import utils.PasswordUtil;

// Everything the Patient portal needs about the logged-in patient himself:
// profile, photo, dashboard numbers, and deleting his own account.
// Every query is limited to the patient's own id, so nobody can touch another patient's data.
public final class PatientService {

    private PatientService() {}

    public static final List<String> BLOOD_GROUPS =
            List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    private static final String GONE = "Your account no longer exists.";

    // ---------- PROFILE ----------
    public static PatientProfile getProfile(int id) throws DataException {
        String sql = "SELECT id, username, name, age, gender, disease, contact, email, address, "
                + "blood_group, medical_notes FROM patients WHERE id = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataException(GONE);
                }
                return new PatientProfile(rs.getInt("id"), rs.getString("username"),
                        rs.getString("name"), rs.getInt("age"), rs.getString("gender"),
                        orEmpty(rs.getString("disease")), orEmpty(rs.getString("contact")),
                        orEmpty(rs.getString("email")), orEmpty(rs.getString("address")),
                        rs.getString("blood_group"), orEmpty(rs.getString("medical_notes")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // email / address / bloodGroup / notes may be empty (stored as NULL).
    public static void updateProfile(int id, String name, int age, String gender, String disease,
                                     String contact, String email, String address,
                                     String bloodGroup, String notes) throws DataException {
        String sql = "UPDATE patients SET name = ?, age = ?, gender = ?, disease = ?, contact = ?, "
                + "email = ?, address = ?, blood_group = ?, medical_notes = ?, updated_at = now() "
                + "WHERE id = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, age);
            ps.setString(3, gender);
            ps.setString(4, disease);
            ps.setString(5, contact);
            ps.setString(6, nullIfEmpty(email));
            ps.setString(7, nullIfEmpty(address));
            ps.setString(8, nullIfEmpty(bloodGroup));
            ps.setString(9, nullIfEmpty(notes));
            ps.setInt(10, id);
            if (ps.executeUpdate() == 0) {
                throw new DataException(GONE);
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- PHOTO ----------
    public static byte[] loadPhoto(int id) throws DataException {
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("SELECT photo FROM patients WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBytes(1) : null;
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static void savePhoto(int id, byte[] png) throws DataException {
        writePhoto(id, png);
    }

    public static void removePhoto(int id) throws DataException {
        writePhoto(id, null);
    }

    private static void writePhoto(int id, byte[] data) throws DataException {
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE patients SET photo = ?, updated_at = now() WHERE id = ?")) {
            if (data == null) ps.setNull(1, Types.BINARY); else ps.setBytes(1, data);
            ps.setInt(2, id);
            if (ps.executeUpdate() == 0) {
                throw new DataException(GONE);
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- EXISTS (used by the "account was deleted" watcher) ----------
    public static boolean exists(int id) throws DataException {
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM patients WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- DOCTOR DROPDOWN (for booking and billing) ----------
    public static List<Choice> doctorChoices() throws DataException {
        List<Choice> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT id, name, specialization FROM doctors ORDER BY name, id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                out.add(new Choice(id, rs.getString("name") + " - " + rs.getString("specialization")
                        + "  (#" + id + ")"));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    // ---------- DASHBOARD NUMBERS ----------
    public static PatientStats stats(int id) throws DataException {
        String totals = "SELECT "
                + "(SELECT COUNT(*) FROM appointments WHERE patient_id = ?), "
                + "(SELECT COUNT(*) FROM billing WHERE patient_id = ?), "
                + "(SELECT COALESCE(SUM(amount), 0) FROM billing WHERE patient_id = ?), "
                + "(SELECT COALESCE(SUM(amount), 0) FROM billing WHERE patient_id = ? AND payment_status = 'Unpaid'), "
                + "(SELECT COUNT(*) FROM billing WHERE patient_id = ? AND payment_status = 'Paid'), "
                + "(SELECT COUNT(*) FROM billing WHERE patient_id = ? AND payment_status = 'Unpaid')";
        String next = "SELECT d.name, a.appointment_date, a.appointment_time "
                + "FROM appointments a JOIN doctors d ON d.id = a.doctor_id "
                + "WHERE a.patient_id = ? AND a.status = 'Pending' "
                + "AND (a.appointment_date + a.appointment_time) >= ? "
                + "ORDER BY a.appointment_date, a.appointment_time LIMIT 1";

        Map<String, Integer> byStatus = new LinkedHashMap<>();
        byStatus.put("Pending", 0);
        byStatus.put("Completed", 0);
        byStatus.put("Cancelled", 0);

        try (Connection c = Db.open()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT status, COUNT(*) FROM appointments WHERE patient_id = ? GROUP BY status")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        byStatus.put(rs.getString(1), rs.getInt(2));
                    }
                }
            }
            String nextText = null;
            try (PreparedStatement ps = c.prepareStatement(next)) {
                ps.setInt(1, id);
                ps.setTimestamp(2, Timestamp.valueOf(LocalDateTime.now()));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        LocalDate date = rs.getDate(2).toLocalDate();
                        LocalTime time = rs.getTime(3).toLocalTime().withSecond(0).withNano(0);
                        nextText = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
                                + " at " + time + " with " + rs.getString(1);
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(totals)) {
                for (int i = 1; i <= 6; i++) {
                    ps.setInt(i, id);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return new PatientStats(rs.getInt(1), rs.getInt(2), rs.getDouble(3),
                            rs.getDouble(4), rs.getInt(5), rs.getInt(6), byStatus, nextText);
                }
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- DELETE MY ACCOUNT ----------
    // Re-checks the password, then uses the SAME deletion method as the Admin
    // (appointments removed, paid bills -> 'Deleted Patient', unpaid bills kept).
    public static void deleteOwnAccount(int id, String password) throws DataException {
        String hash;
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM patients WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataException(GONE);
                }
                hash = rs.getString(1);
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        if (!PasswordUtil.verify(password, hash)) {
            throw new DataException("Wrong password. Your account was NOT deleted.");
        }
        AccountService.deletePatient(id);
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String nullIfEmpty(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
