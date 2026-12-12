package models;

// Everything a doctor can see and edit about himself (the photo is loaded separately).
public record DoctorProfile(int id, String username, String name, int experience, String gender,
                            String specialization, String contact, String email,
                            String qualification) {}
