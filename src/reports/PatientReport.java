package reports;

import java.util.ArrayList;
import java.util.List;
import models.MyAppointment;
import models.MyBill;
import models.PatientProfile;
import models.PatientStats;
import services.DataException;
import services.PatientAppointmentService;
import services.PatientBillService;
import services.PatientService;
import utils.Fmt;

// "My Report" of the Patient portal: profile, summary, all appointments, all bills.
public final class PatientReport {

    private PatientReport() {}

    public static byte[] build(int patientId) throws DataException {
        PatientProfile p = PatientService.getProfile(patientId);
        byte[] photo = PatientService.loadPhoto(patientId);
        PatientStats s = PatientService.stats(patientId);
        List<MyAppointment> appointments = PatientAppointmentService.list(patientId);
        List<MyBill> bills = PatientBillService.list(patientId);

        try {
            ReportDoc d = new ReportDoc("Patient Report");
            d.title("Patient Report", "Your profile, appointments and bills in one place.");

            d.profile(photo, p.name(), new String[][] {
                    {"Username", p.username()},
                    {"Age", String.valueOf(p.age())},
                    {"Gender", p.gender()},
                    {"Blood group", p.bloodGroup()},
                    {"Contact", p.contact()},
                    {"Email", p.email()},
                    {"Address", p.address()},
                    {"Disease / condition", p.disease()},
                    {"Medical notes", p.medicalNotes()}
            }, ReportDoc.BLUE);

            double paid = s.billed() - s.unpaidAmount();
            d.section("Summary", ReportDoc.BLUE);
            d.stats(ReportDoc.BLUE, new String[][] {
                    {"APPOINTMENTS", String.valueOf(s.appointments())},
                    {"PENDING", String.valueOf(s.appointmentsByStatus().getOrDefault("Pending", 0))},
                    {"COMPLETED", String.valueOf(s.appointmentsByStatus().getOrDefault("Completed", 0))},
                    {"CANCELLED", String.valueOf(s.appointmentsByStatus().getOrDefault("Cancelled", 0))}
            });
            d.stats(ReportDoc.GREEN, new String[][] {
                    {"BILLS", String.valueOf(s.bills())},
                    {"TOTAL BILLED", Fmt.money(s.billed())},
                    {"PAID", Fmt.money(paid)},
                    {"STILL UNPAID", Fmt.money(s.unpaidAmount())}
            });

            d.section("My Appointments", ReportDoc.PURPLE);
            List<String[]> rows = new ArrayList<>();
            for (MyAppointment a : appointments) {
                rows.add(new String[] {a.date().toString(), a.time().toString(), a.doctorName(),
                        a.specialization(), a.type(), a.status(), a.reason()});
            }
            d.table(new String[] {"Date", "Time", "Doctor", "Specialization", "Type", "Status", "Reason"},
                    new float[] {1.5f, 1f, 2.2f, 2f, 1.5f, 1.4f, 2.6f}, rows, ReportDoc.PURPLE,
                    null, new int[] {5}, "You have no appointments yet.");

            d.section("My Bills", ReportDoc.GREEN);
            List<String[]> billRows = new ArrayList<>();
            for (MyBill b : bills) {
                billRows.add(new String[] {String.valueOf(b.id()), b.doctorName(), b.service(),
                        Fmt.money(b.amount()), b.status(), b.created().toString(),
                        b.paidOn() == null ? "-" : b.paidOn().toString()});
            }
            d.table(new String[] {"ID", "Doctor", "Service", "Amount", "Status", "Created", "Paid on"},
                    new float[] {0.7f, 2.4f, 2.4f, 1.6f, 1.2f, 1.6f, 1.6f}, billRows, ReportDoc.GREEN,
                    new int[] {3}, new int[] {4}, "You have no bills yet.");

            return d.finish();
        } catch (RuntimeException e) {
            throw new DataException("Could not create the PDF report: " + e.getMessage());
        }
    }
}
