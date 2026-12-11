package models;

import java.time.LocalDate;

// One bill as the PATIENT sees it. doctorId is null if that doctor deleted the account.
// paidOn is null while the bill is unpaid.
public record MyBill(int id, Integer doctorId, String doctorName, String service,
                     double amount, String status, LocalDate created, LocalDate paidOn) {}
