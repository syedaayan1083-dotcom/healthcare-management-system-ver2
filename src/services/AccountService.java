package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

// THE one place that deletes a person. Used by the Admin now, and by the
// "Delete Account" buttons of the portals later, so the rules are identical:
//   - appointments are deleted (ON DELETE CASCADE)
//   - paid bills stay, name replaced by 'Deleted Patient' / 'Deleted Doctor'
//   - unpaid bills stay with the original name
// Everything runs in ONE transaction: all or nothing.
public final class AccountService {

    private AccountService() {}

    public static void deletePatient(int id) throws DataException {
        try (Connection c = Db.open()) {
            c.setAutoCommit(false);
            try {
                run(c, "UPDATE billing SET patient_id = NULL, patient_name_snapshot = 'Deleted Patient' "
                        + "WHERE patient_id = ? AND payment_status = 'Paid'", id);
                run(c, "UPDATE billing SET patient_id = NULL "
                        + "WHERE patient_id = ? AND payment_status = 'Unpaid'", id);
                int rows = run(c, "DELETE FROM patients WHERE id = ?", id);
                if (rows == 0) {
                    throw new DataException("That patient no longer exists.");
                }
                c.commit();
            } catch (SQLException | DataException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static void deleteDoctor(int id) throws DataException {
        try (Connection c = Db.open()) {
            c.setAutoCommit(false);
            try {
                run(c, "UPDATE billing SET doctor_id = NULL, doctor_name_snapshot = 'Deleted Doctor' "
                        + "WHERE doctor_id = ? AND payment_status = 'Paid'", id);
                run(c, "UPDATE billing SET doctor_id = NULL "
                        + "WHERE doctor_id = ? AND payment_status = 'Unpaid'", id);
                int rows = run(c, "DELETE FROM doctors WHERE id = ?", id);
                if (rows == 0) {
                    throw new DataException("That doctor no longer exists.");
                }
                c.commit();
            } catch (SQLException | DataException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    private static int run(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
}
