package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import models.Billing;
import models.ServiceItem;

public final class BillingService {

    private BillingService() {}

    public static List<Billing> listAll() throws DataException {
        String sql = "SELECT b.id, b.patient_id, b.doctor_id, "
                + "COALESCE(p.name, b.patient_name_snapshot, 'Unknown') AS patient_name, "
                + "COALESCE(d.name, b.doctor_name_snapshot, 'Unknown') AS doctor_name, "
                + "b.service, b.amount, b.payment_status "
                + "FROM billing b "
                + "LEFT JOIN patients p ON p.id = b.patient_id "
                + "LEFT JOIN doctors d ON d.id = b.doctor_id "
                + "ORDER BY b.id DESC";
        List<Billing> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Billing(rs.getInt("id"),
                        rs.getObject("patient_id", Integer.class),
                        rs.getObject("doctor_id", Integer.class),
                        rs.getString("patient_name"), rs.getString("doctor_name"),
                        rs.getString("service"), rs.getDouble("amount"),
                        rs.getString("payment_status")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    public static List<ServiceItem> listServices() throws DataException {
        String sql = "SELECT id, name, category, price FROM services ORDER BY category, price";
        List<ServiceItem> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new ServiceItem(rs.getInt("id"), rs.getString("name"),
                        rs.getString("category"), rs.getDouble("price")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    public static void add(int patientId, int doctorId, ServiceItem service, double amount,
                           String status) throws DataException {
        String sql = "INSERT INTO billing (patient_id, doctor_id, service_id, service, amount, "
                + "payment_status, paid_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            ps.setInt(2, doctorId);
            ps.setInt(3, service.id());
            ps.setString(4, service.name());
            ps.setDouble(5, amount);
            ps.setString(6, status);
            if ("Paid".equals(status)) {
                ps.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            } else {
                ps.setNull(7, Types.TIMESTAMP);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // patientId / doctorId may be null: that keeps whatever the bill already has
    // (needed for bills whose patient or doctor deleted their account).
    public static void update(int id, Integer patientId, Integer doctorId, ServiceItem service,
                              double amount, String status) throws DataException {
        String sql = "UPDATE billing SET "
                + "patient_name_snapshot = CASE WHEN patient_id IS NULL AND ? = 'Paid' "
                + "THEN 'Deleted Patient' ELSE patient_name_snapshot END, "
                + "doctor_name_snapshot = CASE WHEN doctor_id IS NULL AND ? = 'Paid' "
                + "THEN 'Deleted Doctor' ELSE doctor_name_snapshot END, "
                + "patient_id = COALESCE(?, patient_id), doctor_id = COALESCE(?, doctor_id), "
                + "service_id = ?, service = ?, amount = ?, payment_status = ?, "
                + "paid_at = CASE WHEN ? = 'Paid' THEN COALESCE(paid_at, now()) ELSE NULL END "
                + "WHERE id = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, status);
            if (patientId == null) ps.setNull(3, Types.INTEGER); else ps.setInt(3, patientId);
            if (doctorId == null) ps.setNull(4, Types.INTEGER); else ps.setInt(4, doctorId);
            ps.setInt(5, service.id());
            ps.setString(6, service.name());
            ps.setDouble(7, amount);
            ps.setString(8, status);
            ps.setString(9, status);
            ps.setInt(10, id);
            if (ps.executeUpdate() == 0) {
                throw new DataException("That bill no longer exists.");
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static void markPaid(int id) throws DataException {
        String sql = "UPDATE billing SET payment_status = 'Paid', paid_at = now(), "
                + "patient_name_snapshot = CASE WHEN patient_id IS NULL THEN 'Deleted Patient' ELSE patient_name_snapshot END, "
                + "doctor_name_snapshot = CASE WHEN doctor_id IS NULL THEN 'Deleted Doctor' ELSE doctor_name_snapshot END "
                + "WHERE id = ? AND payment_status = 'Unpaid'";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new DataException("That bill is already paid or no longer exists.");
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static void delete(int id) throws DataException {
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("DELETE FROM billing WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }
}
