package reports;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import models.DoctorAppointment;
import models.DoctorProfile;
import models.DoctorStats;
import models.MyEarning;
import services.DataException;
import services.DoctorAppointmentService;
import services.DoctorEarningService;
import services.DoctorService;
import utils.Fmt;

// "My Report" of the Doctor portal: profile, summary, appointments, earnings by service title, every bill.
public final class DoctorReport {

    private DoctorReport() {}

    public static byte[] build(int doctorId) throws DataException {
        DoctorProfile p = DoctorService.getProfile(doctorId);
        byte[] photo = DoctorService.loadPhoto(doctorId);
        DoctorStats s = DoctorService.stats(doctorId);
        List<DoctorAppointment> appointments = DoctorAppointmentService.list(doctorId);
        List<MyEarning> earnings = DoctorEarningService.list(doctorId);

        try {
            ReportDoc d = new ReportDoc("Doctor Report");
            d.title("Doctor Report", "Your profile, appointments and earnings in one place.");

            d.profile(photo, p.name(), new String[][] {
                    {"Username", p.username()},
                    {"Specialization", p.specialization()},
                    {"Experience", p.experience() + " year(s)"},
                    {"Gender", p.gender()},
                    {"Qualification", p.qualification()},
                    {"Contact", p.contact()},
                    {"Email", p.email()}
            }, ReportDoc.PINK);

            d.section("Summary", ReportDoc.PINK);
            d.stats(ReportDoc.PURPLE, new String[][] {
                    {"APPOINTMENTS", String.valueOf(s.appointments())},
                    {"PENDING", String.valueOf(s.appointmentsByStatus().getOrDefault("Pending", 0))},
                    {"COMPLETED", String.valueOf(s.appointmentsByStatus().getOrDefault("Completed", 0))},
                    {"CANCELLED", String.valueOf(s.appointmentsByStatus().getOrDefault("Cancelled", 0))}
            });
            d.stats(ReportDoc.GOLD, new String[][] {
                    {"TOTAL EARNED", Fmt.money(s.earned())},
                    {"PENDING AMOUNT", Fmt.money(s.pending())},
                    {"PAID BILLS", String.valueOf(s.paidBills())},
                    {"UNPAID BILLS", String.valueOf(s.unpaidBills())}
            });

            d.section("My Appointments", ReportDoc.PURPLE);
            List<String[]> rows = new ArrayList<>();
            for (DoctorAppointment a : appointments) {
                String patient = a.patientName() + " (" + a.patientAge()
                        + (a.patientGender().isEmpty() ? "" : ", " + a.patientGender()) + ")";
                rows.add(new String[] {a.date().toString(), a.time().toString(), patient, a.type(),
                        a.status(), a.reason()});
            }
            d.table(new String[] {"Date", "Time", "Patient", "Type", "Status", "Reason"},
                    new float[] {1.5f, 1f, 3f, 1.5f, 1.4f, 3f}, rows, ReportDoc.PURPLE,
                    null, new int[] {4}, "You have no appointments yet.");

            // Earnings grouped by the service title (Surgery, Consultation...) - PAID bills only
            Map<String, double[]> byService = new LinkedHashMap<>();
            for (MyEarning e : earnings) {
                if ("Paid".equals(e.status())) {
                    double[] v = byService.computeIfAbsent(e.service(), k -> new double[2]);
                    v[0] += 1;
                    v[1] += e.amount();
                }
            }
            d.section("Earnings by Service (paid bills)", ReportDoc.GOLD);
            List<String[]> serviceRows = new ArrayList<>();
            byService.forEach((service, v) -> serviceRows.add(
                    new String[] {service, String.valueOf((int) v[0]), Fmt.money(v[1])}));
            d.table(new String[] {"Service", "Paid bills", "Total earned"},
                    new float[] {4f, 1.5f, 2f}, serviceRows, ReportDoc.GOLD,
                    new int[] {1, 2}, null, "No paid bills yet, so nothing has been earned so far.");

            d.section("All My Bills", ReportDoc.GOLD);
            List<String[]> billRows = new ArrayList<>();
            for (MyEarning e : earnings) {
                billRows.add(new String[] {String.valueOf(e.id()), e.service(), e.patientName(),
                        Fmt.money(e.amount()), e.status(), e.created().toString(),
                        e.paidOn() == null ? "-" : e.paidOn().toString()});
            }
            d.table(new String[] {"ID", "Earning for (service)", "Patient", "Amount", "Status", "Created", "Paid on"},
                    new float[] {0.7f, 2.4f, 2.4f, 1.6f, 1.2f, 1.6f, 1.6f}, billRows, ReportDoc.GOLD,
                    new int[] {3}, new int[] {4}, "No bills yet.");

            return d.finish();
        } catch (RuntimeException e) {
            throw new DataException("Could not create the PDF report: " + e.getMessage());
        }
    }
}
