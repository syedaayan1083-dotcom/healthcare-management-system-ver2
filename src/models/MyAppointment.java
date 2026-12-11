package models;

import java.time.LocalDate;
import java.time.LocalTime;

// One appointment as the PATIENT sees it (his own, with the doctor's details).
public record MyAppointment(int id, int doctorId, String doctorName, String specialization,
                            LocalDate date, LocalTime time, String type, String status,
                            String reason) {}
