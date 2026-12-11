package models;

import java.util.Map;

// The numbers on the Patient dashboard. nextAppointment is null when there is none.
public record PatientStats(int appointments, int bills, double billed, double unpaidAmount,
                           int paid, int unpaid, Map<String, Integer> appointmentsByStatus,
                           String nextAppointment) {}
