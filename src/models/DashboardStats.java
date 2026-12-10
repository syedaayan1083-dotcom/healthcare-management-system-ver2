package models;

import java.util.Map;

public record DashboardStats(int patients, int doctors, int appointments, int bills,
                             double revenue, int paid, int unpaid,
                             Map<String, Integer> appointmentsByStatus) {}
