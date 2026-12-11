package utils;

import models.Role;

// Remembers who is using the app right now.
public final class Session {

    private static Role role;            // chosen on the start page
    private static int userId;           // filled after a successful login
    private static String displayName;

    private Session() {}

    public static Role getRole() { return role; }
    public static void setRole(Role r) { role = r; }
    public static int getUserId() { return userId; }
    public static String getDisplayName() { return displayName; }
    public static void setDisplayName(String name) { displayName = name; }

    public static void logIn(Role r, int id, String name) {
        role = r;
        userId = id;
        displayName = name;
    }

    public static void clear() {
        role = null;
        userId = 0;
        displayName = null;
    }
}
