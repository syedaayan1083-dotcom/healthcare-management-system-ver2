package models;

// patientId / doctorId are null when that person deleted their account.
public record Billing(int id, Integer patientId, Integer doctorId, String patientName,
                      String doctorName, String service, double amount, String status) {}
