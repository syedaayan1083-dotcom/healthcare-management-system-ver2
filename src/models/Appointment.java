package models;

import java.time.LocalDate;
import java.time.LocalTime;

public record Appointment(int id, int patientId, int doctorId, String patientName,
                          String doctorName, LocalDate date, LocalTime time,
                          String type, String status) {}
