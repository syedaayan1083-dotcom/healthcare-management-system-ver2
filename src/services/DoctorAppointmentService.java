package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import models.DoctorAppointment;

// A doctor's own appointments. The doctor can only move a PENDING appointment forward:
//   Pending -> Completed  (only once it has started)
//   Pending -> Cancelled
// He cannot reopen a finished appointment or change the date/time (that is for patient / Admin),
// so the double-booking and 3-hour surgery rules cannot be bypassed from here.
// Completing or cancelling a Pending surgery frees the doctor's 3-hour block.
public final class DoctorAppointmentService {

    private DoctorAppointmentService() {}

    public static List<DoctorAppointment> list(int doctorId) throws DataException {
        String sql = "SELECT a.id, a.patient_id, p.name AS patient_name, p.age, p.gender, "
                + "a.appointment_date, a.appointment_time, a.appointment_type, a.status, "
                + "COALESCE(a.reason, '') AS reason "
                + "FROM appointments a JOIN patients p ON p.id = a.patient_id "
                + "WHERE a.doctor_id = ? "
                + "ORDER BY a.appointment_date DESC, a.appointment_time DESC, a.id DESC";
        List<DoctorAppointment> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String gender = rs.getString("gender");
                    out.add(new DoctorAppointment(rs.getInt("id"), rs.getInt("patient_id"),
                            rs.getString("patient_name"), rs.getInt("age"), gender == null ? "" : gender,
                            rs.getDate("appointment_date").toLocalDate(),
                            rs.getTime("appointment_time").toLocalTime().withSecond(0).withNano(0),
                            rs.getString("appointment_type"), rs.getString("status"),
                            rs.getString("reason")));
                }
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    public static void complete(int doctorId, int id) throws DataException {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        String sql = "UPDATE appointments SET status = 'Completed', updated_at = now() "
                + "WHERE id = ? AND doctor_id = ? AND status = 'Pending' "
                + "AND (appointment_date + appointment_time) <= ?";
        try (Connection c = Db.open()) {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, id);
                ps.setInt(2, doctorId);
                ps.setTimestamp(3, now);
                if (ps.executeUpdate() > 0) {
                    return;
                }
            }
            // Nothing changed: find out WHY, so the message is useful.
            String why = "SELECT status, (appointment_date + appointment_time) > ? AS in_future "
                    + "FROM appointments WHERE id = ? AND doctor_id = ?";
            try (PreparedStatement ps = c.prepareStatement(why)) {
                ps.setTimestamp(1, now);
                ps.setInt(2, id);
                ps.setInt(3, doctorId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DataException("That appointment no longer exists.");
                    }
                    if (!"Pending".equals(rs.getString("status"))) {
                        throw new DataException("Only a PENDING appointment can be completed.");
                    }
                    throw new DataException("This appointment has not started yet, so it cannot be completed. "
                            + "You can cancel it instead.");
                }
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static void cancel(int doctorId, int id) throws DataException {
        String sql = "UPDATE appointments SET status = 'Cancelled', updated_at = now() "
                + "WHERE id = ? AND doctor_id = ? AND status = 'Pending'";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, doctorId);
            if (ps.executeUpdate() == 0) {
                throw new DataException("Only a PENDING appointment can be cancelled "
                        + "(this one may already be finished or removed).");
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }
}
