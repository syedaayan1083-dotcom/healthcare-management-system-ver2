package models;

public record Doctor(int id, String name, int experience, String gender,
                     String specialization, String contact, String createdBy) {
    public String account() { return "SELF".equals(createdBy) ? "Portal account" : "Added by admin"; }
}
