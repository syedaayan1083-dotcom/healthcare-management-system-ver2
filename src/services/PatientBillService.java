package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import models.MyBill;

// A patient's own bills. The patient can create a bill (the price comes from the price list,
// never from the screen), see his history, and pay (simulated). He cannot edit or delete a bill:
// otherwise a patient could shrink or erase what he owes.
public final class PatientBillService {

    private PatientBillService() {}

    public static List<MyBill> list(int patientId) throws DataException {
        String sql = "SELECT b.id, b.doctor_id, COALESCE(d.name, b.doctor_name_snapshot, 'Unknown') AS doctor_name, "
                + "b.service, b.amount, b.payment_status, b.created_at, b.paid_at "
                + "FROM billing b LEFT JOIN doctors d ON d.id = b.doctor_id "
                + "WHERE b.patient_id = ? ORDER BY b.id DESC";
        List<MyBill> out = new ArrayList<>();
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp paid = rs.getTimestamp("paid_at");
                    out.add(new MyBill(rs.getInt("id"), rs.getObject("doctor_id", Integer.class),
                            rs.getString("doctor_name"), rs.getString("service"),
                            rs.getDouble("amount"), rs.getString("payment_status"),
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
    // Later price changes therefore never change this bill.
    public static void create(int patientId, int doctorId, int serviceId) throws DataException {
        String sql = "INSERT INTO billing (patient_id, doctor_id, service_id, service, amount, payment_status) "
                + "SELECT ?, ?, s.id, s.name, s.price, 'Unpaid' FROM services s "
                + "WHERE s.id = ? AND s.price > 0";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, doctorId);
            ps.setInt(3, serviceId);
            if (ps.executeUpdate() == 0) {
                throw new DataException("That service is not available any more. Please choose another one.");
            }
        } catch (SQLException e) {
            if (Db.isForeignKeyViolation(e)) {
                String m = String.valueOf(e.getMessage());
                throw new DataException(m.contains("doctor_id")
                        ? "That doctor no longer exists. Please choose another doctor."
                        : "Your account no longer exists.");
            }
            throw Db.fail(e);
        }
    }

    // Simulated payment: no real money moves. Only PAID bills count as the doctor's earnings.
    public static void pay(int patientId, int billId) throws DataException {
        String sql = "UPDATE billing SET payment_status = 'Paid', paid_at = now(), "
                + "doctor_name_snapshot = CASE WHEN doctor_id IS NULL THEN 'Deleted Doctor' ELSE doctor_name_snapshot END "
                + "WHERE id = ? AND patient_id = ? AND payment_status = 'Unpaid'";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, billId);
            ps.setInt(2, patientId);
            if (ps.executeUpdate() == 0) {
                throw new DataException("This bill is already paid or no longer exists.");
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }
}
