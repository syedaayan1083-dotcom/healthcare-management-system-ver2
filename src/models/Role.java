package models;

public enum Role {
    ADMIN("Admin"), PATIENT("Patient"), DOCTOR("Doctor");

    private final String label;

    Role(String label) { this.label = label; }

    public String label() { return label; }
}
