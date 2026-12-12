package models;

import java.time.LocalDate;
import java.time.LocalTime;

// One appointment as the DOCTOR sees it (his own, with a few details of the patient).
public record DoctorAppointment(int id, int patientId, String patientName, int patientAge,
                                String patientGender, LocalDate date, LocalTime time,
                                String type, String status, String reason) {}
