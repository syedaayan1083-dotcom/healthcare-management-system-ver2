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
import models.Appointment;

public final class AppointmentService {

    private AppointmentService() {}

    public static final List<String> TYPES = List.of("Consultation", "Surgery", "Follow-up", "Checkup");
    public static final List<String> STATUSES = List.of("Pending", "Completed", "Cancelled");

    public static List<Appointment> listAll() throws DataException {
        String sql = "SELECT a.id, a.patient_id, a.doctor_id, p.name AS patient_name, d.name AS doctor_name, "
                + "a.appointment_date, a.appointment_time, a.appointment_type, a.status "
                + "FROM appointments a "
                + "JOIN patients p ON p.id = a.patient_id "
                + "JOIN doctors d ON d.id = a.doctor_id "
                + "ORDER BY a.appointment_date DESC, a.appointment_time DESC, a.id DESC";
        List<Appointment> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Appointment(rs.getInt("id"), rs.getInt("patient_id"), rs.getInt("doctor_id"),
                        rs.getString("patient_name"), rs.getString("doctor_name"),
                        rs.getDate("appointment_date").toLocalDate(),
                        rs.getTime("appointment_time").toLocalTime().withSecond(0).withNano(0),
                        rs.getString("appointment_type"), rs.getString("status")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    public static void add(int patientId, int doctorId, LocalDate date, LocalTime time,
                       String type, String status) throws DataException {
        // Keep the existing appointment validation.
        validate(date, time, status);
        String sql = "INSERT INTO appointments (patient_id, doctor_id, appointment_date, "
                + "appointment_time, appointment_type, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.open()) {
            // Start a transaction so the doctor's row lock remains active
            // until the appointment has been inserted.
            c.setAutoCommit(false);
            try 
            {
                // Only Pending appointments need to pass the availability check.
                if ("Pending".equals(status)) {
                // Check whether an existing surgery blocks this appointment.
                DoctorAvailabilityService.checkSurgeryAvailability(c, doctorId, date, time, -1);
                // If this new appointment is a surgery, make sure
                // no other appointment is already booked during its
                // following three-hour blocking period.
                if ("Surgery".equals(type)) {
                    DoctorAvailabilityService.checkNoAppointmentsDuringNewSurgery(c, doctorId, date, time, -1);
                }}
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, patientId);
                    ps.setInt(2, doctorId);
                    ps.setDate(3, java.sql.Date.valueOf(date));
                    ps.setTime(4, java.sql.Time.valueOf(time));
                    ps.setString(5, type);
                    ps.setString(6, status);
                    ps.executeUpdate();
                }
                // Save the appointment and release the lock.
                c.commit();
            } catch (DataException e) {
                // If the availability check fails, undo the transaction.
                c.rollback();
                throw e;
            } catch (SQLException e) {
                // If the database insert fails, undo the transaction.
                c.rollback();
                throw translate(e);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public static void update(int id, int patientId, int doctorId, LocalDate date, LocalTime time,
                          String type, String status) throws DataException {
        // Keep the existing appointment validation.
        validate(date, time, status);
        String sql = "UPDATE appointments SET patient_id = ?, doctor_id = ?, appointment_date = ?, "
                + "appointment_time = ?, appointment_type = ?, status = ?, updated_at = now() WHERE id = ?";
        try (Connection c = Db.open()) {
            // Start a transaction so the doctor's row lock stays active
            // until the appointment has been updated.
            c.setAutoCommit(false);
            try 
            {
                // Only Pending appointments need to pass the availability check.
                // Pass the current appointment ID so it does not block itself.
                if ("Pending".equals(status)) {
                // Check whether an existing surgery blocks this appointment.
                // The current appointment ID is ignored.
                DoctorAvailabilityService.checkSurgeryAvailability(c, doctorId, date, time, id);
                // If Admin is creating or rescheduling this appointment as
                // a Surgery, check the following three-hour period as well.
                if ("Surgery".equals(type)) {
                    DoctorAvailabilityService.checkNoAppointmentsDuringNewSurgery(c, doctorId, date, time, id);
                }}
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, patientId);
                    ps.setInt(2, doctorId);
                    ps.setDate(3, java.sql.Date.valueOf(date));
                    ps.setTime(4, java.sql.Time.valueOf(time));
                    ps.setString(5, type);
                    ps.setString(6, status);
                    ps.setInt(7, id);
                    if (ps.executeUpdate() == 0) {
                        throw new DataException("That appointment no longer exists.");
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

    public static void delete(int id) throws DataException {
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("DELETE FROM appointments WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // A Pending appointment cannot be in the past (Completed/Cancelled records can be).
    private static void validate(LocalDate date, LocalTime time, String status) throws DataException {
        if ("Pending".equals(status) && LocalDateTime.of(date, time).isBefore(LocalDateTime.now())) {
            throw new DataException("A pending appointment cannot be in the past.");
        }
    }

    // The database itself refuses two active appointments for one doctor at the same moment.
    private static DataException translate(SQLException e) {
        if (Db.isUniqueViolation(e)) {
            return new DataException("That doctor is already booked at this date and time. Please choose another slot.");
        }
        return Db.fail(e);
    }
}
