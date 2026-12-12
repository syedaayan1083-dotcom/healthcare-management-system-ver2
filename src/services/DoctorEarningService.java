package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import models.MyEarning;

// A doctor's own bills. Only PAID bills are earnings; unpaid ones are "pending".
// The doctor can bill one of HIS patients (price from the price list) and cancel an UNPAID bill
// of his own. He cannot mark a bill as paid (the patient pays) and cannot touch paid bills.
public final class DoctorEarningService {

    private DoctorEarningService() {}

    public static List<MyEarning> list(int doctorId) throws DataException {
        String sql = "SELECT b.id, COALESCE(p.name, b.patient_name_snapshot, 'Unknown') AS patient_name, "
                + "b.service, b.amount, b.payment_status, b.created_at, b.paid_at "
                + "FROM billing b LEFT JOIN patients p ON p.id = b.patient_id "
                + "WHERE b.doctor_id = ? ORDER BY b.id DESC";
        List<MyEarning> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, doctorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp paid = rs.getTimestamp("paid_at");
                    out.add(new MyEarning(rs.getInt("id"), rs.getString("patient_name"),
                            rs.getString("service"), rs.getDouble("amount"), rs.getString("payment_status"),
                            rs.getTimestamp("created_at").toLocalDateTime().toLocalDate(),
                            paid == null ? null : paid.toLocalDateTime().toLocalDate()));
                }
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    // The amount is copied from the services price list inside the database.
    public static void createBill(int doctorId, int patientId, int serviceId) throws DataException {
        String own = "SELECT 1 FROM appointments WHERE doctor_id = ? AND patient_id = ?";
        String sql = "INSERT INTO billing (patient_id, doctor_id, service_id, service, amount, payment_status) "
                + "SELECT ?, ?, s.id, s.name, s.price, 'Unpaid' FROM services s "
                + "WHERE s.id = ? AND s.price > 0";
        try (Connection c = Db.open()) {
            try (PreparedStatement ps = c.prepareStatement(own)) {
                ps.setInt(1, doctorId);
                ps.setInt(2, patientId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DataException("You can only bill patients who have an appointment with you.");
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, patientId);
                ps.setInt(2, doctorId);
                ps.setInt(3, serviceId);
                if (ps.executeUpdate() == 0) {
                    throw new DataException("That service is not available any more. Please choose another one.");
                }
            }
        } catch (SQLException e) {
            if (Db.isForeignKeyViolation(e)) {
                String m = String.valueOf(e.getMessage());
                throw new DataException(m.contains("patient_id")
                        ? "That patient no longer exists."
                        : "Your account no longer exists.");
            }
            throw Db.fail(e);
        }
    }

    // Cancelling = removing an UNPAID bill that names this doctor. Paid bills are earnings and stay.
    public static void deleteUnpaid(int doctorId, int billId) throws DataException {
        String sql = "DELETE FROM billing WHERE id = ? AND doctor_id = ? AND payment_status = 'Unpaid'";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, billId);
            ps.setInt(2, doctorId);
            if (ps.executeUpdate() == 0) {
                throw new DataException("Only an UNPAID bill of yours can be cancelled "
                        + "(this one may already be paid or removed).");
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }
}
