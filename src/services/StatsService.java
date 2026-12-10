package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.DashboardStats;
import models.DoctorEarning;

// Numbers for the Admin dashboard and the Doctor Earnings window.
public final class StatsService {

    private StatsService() {}

    public static DashboardStats dashboard() throws DataException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM patients), "
                + "(SELECT COUNT(*) FROM doctors), "
                + "(SELECT COUNT(*) FROM appointments), "
                + "(SELECT COUNT(*) FROM billing), "
                + "(SELECT COALESCE(SUM(amount), 0) FROM billing WHERE payment_status = 'Paid'), "
                + "(SELECT COUNT(*) FROM billing WHERE payment_status = 'Paid'), "
                + "(SELECT COUNT(*) FROM billing WHERE payment_status = 'Unpaid')";
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        byStatus.put("Pending", 0);
        byStatus.put("Completed", 0);
        byStatus.put("Cancelled", 0);

        try (Connection c = Db.open()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT status, COUNT(*) FROM appointments GROUP BY status");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    byStatus.put(rs.getString(1), rs.getInt(2));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new DashboardStats(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4),
                        rs.getDouble(5), rs.getInt(6), rs.getInt(7), byStatus);
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static List<DoctorEarning> earnings() throws DataException {
        String sql = "SELECT d.id, d.name, d.specialization, "
                + "COUNT(b.id) FILTER (WHERE b.payment_status = 'Paid') AS paid_bills, "
                + "COALESCE(SUM(b.amount) FILTER (WHERE b.payment_status = 'Paid'), 0) AS earned, "
                + "COALESCE(SUM(b.amount) FILTER (WHERE b.payment_status = 'Unpaid'), 0) AS pending "
                + "FROM doctors d LEFT JOIN billing b ON b.doctor_id = d.id "
                + "GROUP BY d.id, d.name, d.specialization "
                + "ORDER BY earned DESC, d.name";
        List<DoctorEarning> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new DoctorEarning(rs.getInt("id"), rs.getString("name"),
                        rs.getString("specialization"), rs.getInt("paid_bills"),
                        rs.getDouble("earned"), rs.getDouble("pending")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }
}
