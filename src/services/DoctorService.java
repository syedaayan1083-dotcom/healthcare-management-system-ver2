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
import models.DoctorProfile;
import models.DoctorStats;
import utils.PasswordUtil;

// Everything the Doctor portal needs about the logged-in doctor himself:
// profile, photo, dashboard numbers, and deleting his own account.
// Every query is limited to the doctor's own id.
public final class DoctorService {

    private DoctorService() {}

    private static final String GONE = "Your account no longer exists.";

    // ---------- PROFILE ----------
    public static DoctorProfile getProfile(int id) throws DataException {
        String sql = "SELECT id, username, name, experience, gender, specialization, contact, "
                + "email, qualification FROM doctors WHERE id = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataException(GONE);
                }
                return new DoctorProfile(rs.getInt("id"), rs.getString("username"),
                        rs.getString("name"), rs.getInt("experience"), orEmpty(rs.getString("gender")),
                        rs.getString("specialization"), orEmpty(rs.getString("contact")),
                        orEmpty(rs.getString("email")), orEmpty(rs.getString("qualification")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // email / qualification may be empty (stored as NULL).
    public static void updateProfile(int id, String name, int experience, String gender,
                                     String specialization, String contact, String email,
                                     String qualification) throws DataException {
        String sql = "UPDATE doctors SET name = ?, experience = ?, gender = ?, specialization = ?, "
                + "contact = ?, email = ?, qualification = ?, updated_at = now() WHERE id = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, experience);
            ps.setString(3, gender);
            ps.setString(4, specialization);
            ps.setString(5, contact);
            ps.setString(6, nullIfEmpty(email));
            ps.setString(7, nullIfEmpty(qualification));
            ps.setInt(8, id);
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
             PreparedStatement ps = c.prepareStatement("SELECT photo FROM doctors WHERE id = ?")) {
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
                     "UPDATE doctors SET photo = ?, updated_at = now() WHERE id = ?")) {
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
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM doctors WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- PATIENT DROPDOWN FOR BILLING ----------
    // Only patients who have (or had) an appointment with THIS doctor: a doctor does not
    // get the hospital's whole patient list.
    public static List<Choice> myPatientChoices(int doctorId) throws DataException {
        String sql = "SELECT p.id, p.name FROM patients p WHERE EXISTS "
                + "(SELECT 1 FROM appointments a WHERE a.patient_id = p.id AND a.doctor_id = ?) "
                + "ORDER BY p.name, p.id";
        List<Choice> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    out.add(new Choice(id, rs.getString("name") + "  (#" + id + ")"));
                }
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    // ---------- DASHBOARD NUMBERS ----------
    public static DoctorStats stats(int id) throws DataException {
        String totals = "SELECT "
                + "(SELECT COUNT(*) FROM appointments WHERE doctor_id = ?), "
                + "(SELECT COUNT(*) FROM appointments WHERE doctor_id = ? AND status = 'Pending' "
                + "   AND (appointment_date + appointment_time) >= ?), "
                + "(SELECT COALESCE(SUM(amount), 0) FROM billing WHERE doctor_id = ? AND payment_status = 'Paid'), "
                + "(SELECT COALESCE(SUM(amount), 0) FROM billing WHERE doctor_id = ? AND payment_status = 'Unpaid'), "
                + "(SELECT COUNT(*) FROM billing WHERE doctor_id = ? AND payment_status = 'Paid'), "
                + "(SELECT COUNT(*) FROM billing WHERE doctor_id = ? AND payment_status = 'Unpaid')";
        String next = "SELECT p.name, a.appointment_date, a.appointment_time, a.appointment_type "
                + "FROM appointments a JOIN patients p ON p.id = a.patient_id "
                + "WHERE a.doctor_id = ? AND a.status = 'Pending' "
                + "AND (a.appointment_date + a.appointment_time) >= ? "
                + "ORDER BY a.appointment_date, a.appointment_time LIMIT 1";

        Map<String, Integer> byStatus = new LinkedHashMap<>();
        byStatus.put("Pending", 0);
        byStatus.put("Completed", 0);
        byStatus.put("Cancelled", 0);
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());

        try (Connection c = Db.open()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT status, COUNT(*) FROM appointments WHERE doctor_id = ? GROUP BY status")) {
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
                ps.setTimestamp(2, now);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        LocalDate date = rs.getDate(2).toLocalDate();
                        LocalTime time = rs.getTime(3).toLocalTime().withSecond(0).withNano(0);
                        nextText = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
                                + " at " + time + " with " + rs.getString(1) + " (" + rs.getString(4) + ")";
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(totals)) {
                ps.setInt(1, id);
                ps.setInt(2, id);
                ps.setTimestamp(3, now);
                for (int i = 4; i <= 7; i++) {
                    ps.setInt(i, id);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return new DoctorStats(rs.getInt(1), rs.getInt(2), rs.getDouble(3), rs.getDouble(4),
                            rs.getInt(5), rs.getInt(6), byStatus, nextText);
                }
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- DELETE MY ACCOUNT ----------
    // Re-checks the password, then uses the SAME deletion method as the Admin
    // (appointments removed, paid bills -> 'Deleted Doctor', unpaid bills kept).
    public static void deleteOwnAccount(int id, String password) throws DataException {
        String hash;
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM doctors WHERE id = ?")) {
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
        AccountService.deleteDoctor(id);
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String nullIfEmpty(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
