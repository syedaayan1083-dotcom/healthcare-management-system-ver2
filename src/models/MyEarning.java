package models;

import java.time.LocalDate;

// One bill that pays the doctor. It only becomes earnings once its status is Paid.
// paidOn is null while the bill is unpaid.
public record MyEarning(int id, String patientName, String service, double amount,
                        String status, LocalDate created, LocalDate paidOn) {}
