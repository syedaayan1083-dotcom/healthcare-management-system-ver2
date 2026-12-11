
package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

final class DoctorAvailabilityService {

    private DoctorAvailabilityService() {}

    public static void checkSurgeryAvailability(
            Connection connection,
            int doctorId,
            LocalDate date,
            LocalTime time,
            int ignoreAppointmentId
    ) throws SQLException, DataException {

        // Lock the doctor's database row.
        // This helps prevent simultaneous bookings from bypassing the check.
        String lockSql = "SELECT id FROM doctors WHERE id = ? FOR UPDATE";

        try (PreparedStatement ps = connection.prepareStatement(lockSql)) {
            ps.setInt(1, doctorId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataException(
                        "This doctor no longer exists."
                    );
                }
            }
        }

        // Check whether the requested appointment starts
        // within three hours of an active surgery.
        
String sql =
        "SELECT 1 FROM appointments " +
        "WHERE doctor_id = ? " +
        "AND appointment_type = 'Surgery' " +
        "AND status = 'Pending' " +
        "AND id <> ? " +
        "AND (appointment_date + appointment_time) <= " +
        "(?::date + ?::time) " +
        "AND (appointment_date + appointment_time) > " +
        "(?::date + ?::time) - INTERVAL '3 hours' " +
        "LIMIT 1";



        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setInt(1, doctorId);
            ps.setInt(2, ignoreAppointmentId);

            ps.setDate(3, java.sql.Date.valueOf(date));
            ps.setTime(4, java.sql.Time.valueOf(time));

            ps.setDate(5, java.sql.Date.valueOf(date));
            ps.setTime(6, java.sql.Time.valueOf(time));

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    throw new DataException(
                        "This doctor is unavailable because of a " +
                        "scheduled surgery. Please choose an " +
                        "appointment time outside the three-hour " +
                        "surgery blocking period."
                    );
                }
            }
        }
    }


    public static void checkNoAppointmentsDuringNewSurgery(
        Connection connection,
        int doctorId,
        LocalDate date,
        LocalTime time,
        int ignoreAppointmentId
) throws SQLException, DataException {

    // Find any existing Pending appointment during
    // the three-hour period starting with this surgery.
    String sql =
            "SELECT 1 FROM appointments " +
            "WHERE doctor_id = ? " +
            "AND status = 'Pending' " +
            "AND id <> ? " +
            "AND (appointment_date + appointment_time) >= " +
            "(?::date + ?::time) " +
            "AND (appointment_date + appointment_time) < " +
            "((?::date + ?::time) + INTERVAL '3 hours') " +
            "LIMIT 1";

    try (PreparedStatement ps = connection.prepareStatement(sql)) {

        ps.setInt(1, doctorId);
        ps.setInt(2, ignoreAppointmentId);

        ps.setDate(3, java.sql.Date.valueOf(date));
        ps.setTime(4, java.sql.Time.valueOf(time));

        ps.setDate(5, java.sql.Date.valueOf(date));
        ps.setTime(6, java.sql.Time.valueOf(time));

        try (ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                throw new DataException(
                        "This surgery cannot be scheduled because " +
                        "the doctor already has another appointment " +
                        "during the following three hours. " +
                        "Please resolve that appointment first."
                );
            }
        }
    }
}

}
