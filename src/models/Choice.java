package models;

// One entry of a dropdown: the database id + the text shown to the user.
public record Choice(int id, String label) {
    @Override
    public String toString() { return label; }
}
