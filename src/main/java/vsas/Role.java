package vsas;

/**
 * The type of account a user has. Decides which functions they can access.
 */
public enum Role {
    GUEST("Guest"),
    USER("User"),
    ADMIN("Admin");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }

    public boolean isGuest() {
        return this == GUEST;
    }
}
