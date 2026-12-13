package reports;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import models.Appointment;
import models.Billing;
import models.DashboardStats;
import models.Doctor;
import models.DoctorEarning;
import models.Patient;
import org.openpdf.text.DocumentException;
import services.AppointmentService;
import services.BillingService;
import services.DataException;
import services.PeopleService;
import services.StatsService;
import utils.Fmt;

// The Admin's hospital report: totals, doctor earnings, money still owed, and the full lists.
public final class AdminReport {

    private static final int MAX_ROWS = 300;     // keeps the PDF a sensible size; the note says so

    private AdminReport() {}

    public static byte[] build() throws DataException {
        DashboardStats s = StatsService.dashboard();
        List<DoctorEarning> earnings = StatsService.earnings();
        List<Appointment> appointments = new ArrayList<>(AppointmentService.listAll());
        List<Billing> bills = new ArrayList<>(BillingService.listAll());
        List<Patient> patients = PeopleService.listPatients();
        List<Doctor> doctors = PeopleService.listDoctors();

        appointments.sort(Comparator.comparing(Appointment::date).thenComparing(Appointment::time).reversed());
        bills.sort(Comparator.comparingInt(Billing::id).reversed());

        double outstanding = 0;
        for (Billing b : bills) {
            if ("Unpaid".equals(b.status())) {
                outstanding += b.amount();
            }
        }

        try {
            ReportDoc d = new ReportDoc("Hospital Report");
            d.title("Hospital Report", "Overview of patients, doctors, appointments and money.");

            d.section("Overview", ReportDoc.BLUE);
            d.stats(ReportDoc.BLUE, new String[][] {
                    {"PATIENTS", String.valueOf(s.patients())},
                    {"DOCTORS", String.valueOf(s.doctors())},
                    {"APPOINTMENTS", String.valueOf(s.appointments())},
                    {"BILLS", String.valueOf(s.bills())}
            });
            d.stats(ReportDoc.GREEN, new String[][] {
                    {"REVENUE (PAID)", Fmt.money(s.revenue())},
                    {"PAID BILLS", String.valueOf(s.paid())},
                    {"UNPAID BILLS", String.valueOf(s.unpaid())},
                    {"STILL OWED", Fmt.money(outstanding)}
            });
            d.stats(ReportDoc.PURPLE, new String[][] {
                    {"PENDING APPTS", String.valueOf(s.appointmentsByStatus().getOrDefault("Pending", 0))},
                    {"COMPLETED APPTS", String.valueOf(s.appointmentsByStatus().getOrDefault("Completed", 0))},
                    {"CANCELLED APPTS", String.valueOf(s.appointmentsByStatus().getOrDefault("Cancelled", 0))}
            });

            d.section("Doctor Earnings", ReportDoc.GOLD);
            List<String[]> earnRows = new ArrayList<>();
            double totalEarned = 0;
            double totalPending = 0;
            for (DoctorEarning e : earnings) {
                earnRows.add(new String[] {e.name(), e.specialization(), String.valueOf(e.paidBills()),
                        Fmt.money(e.earned()), Fmt.money(e.pending())});
                totalEarned += e.earned();
                totalPending += e.pending();
            }
            if (!earnRows.isEmpty()) {
                earnRows.add(new String[] {"TOTAL", "", "", Fmt.money(totalEarned), Fmt.money(totalPending)});
            }
            d.table(new String[] {"Doctor", "Specialization", "Paid bills", "Earned", "Pending"},
                    new float[] {3f, 2.6f, 1.2f, 1.8f, 1.8f}, earnRows, ReportDoc.GOLD,
                    new int[] {2, 3, 4}, null, "There are no doctors yet.");

            d.section("Unpaid Bills (money still owed)", ReportDoc.GREEN);
            List<String[]> unpaidRows = new ArrayList<>();
            for (Billing b : bills) {
                if ("Unpaid".equals(b.status())) {
                    unpaidRows.add(new String[] {String.valueOf(b.id()), b.patientName(), b.doctorName(),
                            b.service(), Fmt.money(b.amount())});
                }
            }
            d.table(new String[] {"ID", "Patient", "Doctor", "Service", "Amount"},
                    new float[] {0.7f, 2.6f, 2.6f, 2.4f, 1.6f}, capped(d, unpaidRows, "unpaid bills"),
                    ReportDoc.GREEN, new int[] {4}, null, "Nothing is owed: every bill is paid.");

            d.section("Appointments", ReportDoc.PURPLE);
            List<String[]> apRows = new ArrayList<>();
            for (Appointment a : appointments) {
                apRows.add(new String[] {String.valueOf(a.id()), a.date().toString(), a.time().toString(),
                        a.patientName(), a.doctorName(), a.type(), a.status()});
            }
            d.table(new String[] {"ID", "Date", "Time", "Patient", "Doctor", "Type", "Status"},
                    new float[] {0.7f, 1.5f, 1f, 2.5f, 2.5f, 1.5f, 1.4f}, capped(d, apRows, "appointments"),
                    ReportDoc.PURPLE, null, new int[] {6}, "There are no appointments yet.");

            d.section("Billing", ReportDoc.GREEN);
            List<String[]> billRows = new ArrayList<>();
            for (Billing b : bills) {
                billRows.add(new String[] {String.valueOf(b.id()), b.patientName(), b.doctorName(),
                        b.service(), Fmt.money(b.amount()), b.status()});
            }
            d.table(new String[] {"ID", "Patient", "Doctor", "Service", "Amount", "Status"},
                    new float[] {0.7f, 2.5f, 2.5f, 2.3f, 1.6f, 1.2f}, capped(d, billRows, "bills"),
                    ReportDoc.GREEN, new int[] {4}, new int[] {5}, "There are no bills yet.");

            d.section("Patients", ReportDoc.BLUE);
            List<String[]> patientRows = new ArrayList<>();
            for (Patient p : patients) {
                patientRows.add(new String[] {String.valueOf(p.id()), p.name(), String.valueOf(p.age()),
                        p.gender(), p.disease(), p.contact(), p.account()});
            }
            d.table(new String[] {"ID", "Name", "Age", "Gender", "Disease", "Contact", "Account"},
                    new float[] {0.7f, 2.6f, 0.8f, 1.2f, 2.2f, 1.8f, 1.8f}, capped(d, patientRows, "patients"),
                    ReportDoc.BLUE, null, null, "There are no patients yet.");

            d.section("Doctors", ReportDoc.PINK);
            List<String[]> doctorRows = new ArrayList<>();
            for (Doctor x : doctors) {
                doctorRows.add(new String[] {String.valueOf(x.id()), x.name(), String.valueOf(x.experience()),
                        x.gender(), x.specialization(), x.contact(), x.account()});
            }
            d.table(new String[] {"ID", "Name", "Exp.", "Gender", "Specialization", "Contact", "Account"},
                    new float[] {0.7f, 2.6f, 0.8f, 1.2f, 2.2f, 1.8f, 1.8f}, capped(d, doctorRows, "doctors"),
                    ReportDoc.PINK, null, null, "There are no doctors yet.");

            return d.finish();
        } catch (RuntimeException e) {
            throw new DataException("Could not create the PDF report: " + e.getMessage());
        }
    }

    // Very long lists are cut at MAX_ROWS and the report says so.
    private static List<String[]> capped(ReportDoc d, List<String[]> rows, String what) throws DocumentException {
        if (rows.size() <= MAX_ROWS) {
            return rows;
        }
        d.note("Showing the first " + MAX_ROWS + " of " + rows.size() + " " + what + ".");
        return rows.subList(0, MAX_ROWS);
    }
}
