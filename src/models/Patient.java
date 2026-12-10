package models;

public record Patient(int id, String name, int age, String gender,
                      String disease, String contact, String createdBy) {
    public String account() { return "SELF".equals(createdBy) ? "Portal account" : "Added by admin"; }
}
