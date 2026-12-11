package models;

// Everything a patient can see and edit about himself (the photo is loaded separately).
public record PatientProfile(int id, String username, String name, int age, String gender,
                             String disease, String contact, String email, String address,
                             String bloodGroup, String medicalNotes) {}
