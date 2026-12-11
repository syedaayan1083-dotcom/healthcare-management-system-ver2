package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import models.MyAppointment;

// A patient's own appointments. Every statement is limited to patient_id = the logged-in patient,
// and only PENDING appointments can be changed or cancelled by the patient.
public final class PatientAppointmentService {

    private PatientAppointmentService() {}

    private static final String GONE = "Your account no longer exists.";
    private static final String LOCKED =
            "This appointment can no longer be changed. It may be completed, cancelled or removed.";

    public static List<MyAppointment> list(int patientId) throws DataException {
        String sql = "SELECT a.id, a.doctor_id, d.name AS doctor_name, d.specialization, "
                + "a.appointment_date, a.appointment_time, a.appointment_type, a.status, "
                + "COALESCE(a.reason, '') AS reason "
                + "FROM appointments a JOIN doctors d ON d.id = a.doctor_id "
                + "WHERE a.patient_id = ? "
                + "ORDER BY a.appointment_date DESC, a.appointment_time DESC, a.id DESC";
        List<MyAppointment> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new MyAppointment(rs.getInt("id"), rs.getInt("doctor_id"),
                            rs.getString("doctor_name"), rs.getString("specialization"),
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

    public static void book(int patientId, int doctorId, LocalDate date, LocalTime time,
                        String type, String reason) throws DataException {
        // Check that the date, time, type and reason are valid.
        validate(date, time, type, reason);
        String sql = "INSERT INTO appointments (patient_id, doctor_id, appointment_date, "
                + "appointment_time, appointment_type, status, reason) "
                + "VALUES (?, ?, ?, ?, ?, 'Pending', ?)";
        try (Connection c = Db.open()) {
            // Start a transaction.
            c.setAutoCommit(false);
            try {
                // Check whether a surgery blocks this requested time.
                // -1 means this is a new appointment, not an existing one being edited.
                // Check whether an existing surgery blocks this appointment.
                DoctorAvailabilityService.checkSurgeryAvailability(c, doctorId, date, time, -1);
                // If the patient is booking a Surgery, make sure
                // no other appointment is already booked during
                // the following three-hour period.
                if ("Surgery".equals(type)) {
                    DoctorAvailabilityService.checkNoAppointmentsDuringNewSurgery(c, doctorId, date, time, -1);
                }
                // Keep the existing rule: a patient cannot have two
                // active appointments at the same date and time.
                requireFree(c, patientId, date, time, -1);
                // Insert the new appointment.
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, patientId);
                    ps.setInt(2, doctorId);
                    ps.setDate(3, java.sql.Date.valueOf(date));
                    ps.setTime(4, java.sql.Time.valueOf(time));
                    ps.setString(5, type);
                    ps.setString(6, clean(reason));
                    ps.executeUpdate();
                }
                // Save the booking.
                c.commit();
            } catch (DataException e) {
                c.rollback();
                throw e;
            } catch (SQLException e) {
                c.rollback();
                throw translate(e);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public static void update(int patientId, int id, int doctorId, LocalDate date, LocalTime time,
                          String type, String reason) throws DataException {
        // Validate the new appointment details.
        validate(date, time, type, reason);
        String sql = "UPDATE appointments SET doctor_id = ?, appointment_date = ?, appointment_time = ?, "
                + "appointment_type = ?, reason = ?, updated_at = now() "
                + "WHERE id = ? AND patient_id = ? AND status = 'Pending'";
        try (Connection c = Db.open()) {
            // Start a transaction.
            c.setAutoCommit(false);
            try {
                // Check whether a surgery blocks the new appointment time.
                // Pass the existing appointment ID so it does not block itself.
                // Check whether an existing surgery blocks this appointment.
                DoctorAvailabilityService.checkSurgeryAvailability(c, doctorId, date, time, id);
                // If the updated appointment is a Surgery, check
                // the following three-hour period for existing appointments.
                if ("Surgery".equals(type)) {
                    DoctorAvailabilityService.checkNoAppointmentsDuringNewSurgery(c, doctorId, date, time, id);
                }
                // Preserve the existing rule that a patient cannot have
                // two active appointments at the same date and time.
                requireFree(c, patientId, date, time, id);
                // Update the appointment.
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, doctorId);
                    ps.setDate(2, java.sql.Date.valueOf(date));
                    ps.setTime(3, java.sql.Time.valueOf(time));
                    ps.setString(4, type);
                    ps.setString(5, clean(reason));
                    ps.setInt(6, id);
                    ps.setInt(7, patientId);
                    if (ps.executeUpdate() == 0) {
                        throw new DataException(LOCKED);
                    }
                }
                // Save the changes.
                c.commit();
            } catch (DataException e) {
                c.rollback();
                throw e;
            } catch (SQLException e) {
                c.rollback();
                throw translate(e);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    // Cancelling keeps the record (status Cancelled) and frees the doctor's time slot.
    public static void cancel(int patientId, int id) throws DataException {
        String sql = "UPDATE appointments SET status = 'Cancelled', updated_at = now() "
                + "WHERE id = ? AND patient_id = ? AND status = 'Pending'";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, patientId);
            if (ps.executeUpdate() == 0) {
                throw new DataException(LOCKED);
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- rules ----------
    private static void validate(LocalDate date, LocalTime time, String type, String reason)
            throws DataException {
        if (date == null || time == null || type == null) {
            throw new DataException("Please fill in all the fields.");
        }
        if (LocalDateTime.of(date, time).isBefore(LocalDateTime.now())) {
            throw new DataException("You cannot book an appointment in the past.");
        }
        if (reason != null && reason.trim().length() > 300) {
            throw new DataException("The reason is too long (maximum 300 characters).");
        }
    }

    // The patient cannot be in two places at once (ignoreId = the appointment being edited).
    private static void requireFree(Connection c, int patientId, LocalDate date, LocalTime time,
                                    int ignoreId) throws SQLException, DataException {
        String sql = "SELECT 1 FROM appointments WHERE patient_id = ? AND appointment_date = ? "
                + "AND appointment_time = ? AND status <> 'Cancelled' AND id <> ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setDate(2, java.sql.Date.valueOf(date));
            ps.setTime(3, java.sql.Time.valueOf(time));
            ps.setInt(4, ignoreId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new DataException("You already have an appointment at this date and time.");
                }
            }
        }
    }

    private static String clean(String reason) {
        return reason == null || reason.isBlank() ? null : reason.trim();
    }

    // The database itself refuses two active appointments for one doctor at the same moment.
    private static DataException translate(SQLException e) {
        if (Db.isUniqueViolation(e)) {
            return new DataException("That doctor is already booked at this date and time. Please choose another slot.");
        }
        if (Db.isForeignKeyViolation(e)) {
            String m = String.valueOf(e.getMessage());
            return new DataException(m.contains("doctor_id")
                    ? "That doctor no longer exists. Please choose another doctor."
                    : GONE);
        }
        return Db.fail(e);
    }
}
