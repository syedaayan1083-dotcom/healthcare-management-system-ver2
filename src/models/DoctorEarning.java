package models;

public record DoctorEarning(int doctorId, String name, String specialization,
                            int paidBills, double earned, double pending) {}
