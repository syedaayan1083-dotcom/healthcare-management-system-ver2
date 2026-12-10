package services;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import models.Choice;
import models.Doctor;
import models.Patient;

// Patients and doctors as the Admin sees them (core fields only).
public final class PeopleService {

    private PeopleService() {}

    // ---------- PATIENTS ----------
    public static List<Patient> listPatients() throws DataException {
        String sql = "SELECT id, name, age, gender, disease, contact, created_by FROM patients ORDER BY id";
        List<Patient> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Patient(rs.getInt("id"), rs.getString("name"), rs.getInt("age"),
                        rs.getString("gender"), rs.getString("disease"),
                        rs.getString("contact"), rs.getString("created_by")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    public static void addPatient(String name, int age, String gender, String disease, String contact)
            throws DataException {
        String sql = "INSERT INTO patients (name, age, gender, disease, contact, created_by) "
                + "VALUES (?, ?, ?, ?, ?, 'ADMIN')";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, age);
            ps.setString(3, gender);
            ps.setString(4, disease);
            ps.setString(5, contact);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static void updatePatient(int id, String name, int age, String gender,
                                     String disease, String contact) throws DataException {
        String sql = "UPDATE patients SET name = ?, age = ?, gender = ?, disease = ?, contact = ?, "
                + "updated_at = now() WHERE id = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, age);
            ps.setString(3, gender);
            ps.setString(4, disease);
            ps.setString(5, contact);
            ps.setInt(6, id);
            if (ps.executeUpdate() == 0) {
                throw new DataException("That patient no longer exists (maybe they deleted their account).");
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- DOCTORS ----------
    public static List<Doctor> listDoctors() throws DataException {
        String sql = "SELECT id, name, experience, gender, specialization, contact, created_by "
                + "FROM doctors ORDER BY id";
        List<Doctor> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Doctor(rs.getInt("id"), rs.getString("name"), rs.getInt("experience"),
                        rs.getString("gender"), rs.getString("specialization"),
                        rs.getString("contact"), rs.getString("created_by")));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }

    public static void addDoctor(String name, int experience, String gender,
                                 String specialization, String contact) throws DataException {
        String sql = "INSERT INTO doctors (name, experience, gender, specialization, contact, created_by) "
                + "VALUES (?, ?, ?, ?, ?, 'ADMIN')";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, experience);
            ps.setString(3, gender);
            ps.setString(4, specialization);
            ps.setString(5, contact);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    public static void updateDoctor(int id, String name, int experience, String gender,
                                    String specialization, String contact) throws DataException {
        String sql = "UPDATE doctors SET name = ?, experience = ?, gender = ?, specialization = ?, "
                + "contact = ?, updated_at = now() WHERE id = ?";
        try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, experience);
            ps.setString(3, gender);
            ps.setString(4, specialization);
            ps.setString(5, contact);
            ps.setInt(6, id);
            if (ps.executeUpdate() == 0) {
                throw new DataException("That doctor no longer exists (maybe they deleted their account).");
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
    }

    // ---------- DROPDOWN CHOICES ----------
    public static List<Choice> patientChoices() throws DataException {
        return choices("SELECT id, name FROM patients ORDER BY name, id");
    }

    public static List<Choice> doctorChoices() throws DataException {
        return choices("SELECT id, name FROM doctors ORDER BY name, id");
    }

    private static List<Choice> choices(String sql) throws DataException {
        List<Choice> out = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                out.add(new Choice(id, rs.getString("name") + "  (#" + id + ")"));
            }
        } catch (SQLException e) {
            throw Db.fail(e);
        }
        return out;
    }
}
