package models;

import java.util.Map;

// The numbers on the Doctor dashboard. nextAppointment is null when there is none.
public record DoctorStats(int appointments, int upcoming, double earned, double pending,
                          int paidBills, int unpaidBills, Map<String, Integer> appointmentsByStatus,
                          String nextAppointment) {}
