package vsas;

import java.io.PrintStream;
import java.util.Objects;

/**
 * Makes sure an admin account exists so admin functions can be reached (B5).
 * Run it once at startup, after saved users are loaded.
 */
public class DefaultAdminInitializer {

    public static final String ADMIN_FULL_NAME = "Administrator";
    public static final String ADMIN_ID = "admin";
    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_PASSWORD = "admin";

    private final UserManager users;
    private final PasswordHasher hasher;
    private final PrintStream out;

    public DefaultAdminInitializer(UserManager users, PasswordHasher hasher, PrintStream out) {
        this.users = Objects.requireNonNull(users, "users");
        this.hasher = Objects.requireNonNull(hasher, "hasher");
        this.out = Objects.requireNonNull(out, "out");
    }

    /**
     * Creates the default admin if no admin exists yet.
     *
     * @return true if an admin was created, so the caller knows to save users
     */
    public boolean ensureDefaultAdmin() {
        if (users.hasAdmin()) {
            return false;
        }
        // Usernames may repeat (IMP-1), so only a clash on the unique ID blocks the admin
        if (users.findById(ADMIN_ID).isPresent()) {
            throw new IllegalStateException(
                    "No admin exists but user ID '" + ADMIN_ID + "' is already taken");
        }
        String hash = hasher.hash(ADMIN_PASSWORD);
        users.addUser(new User(ADMIN_FULL_NAME, "", "", ADMIN_ID, ADMIN_USERNAME, hash, Role.ADMIN));
        out.println("Default admin account created. User ID: " + ADMIN_ID
                + ", Username: " + ADMIN_USERNAME
                + ", Password: " + ADMIN_PASSWORD);
        return true;
    }
}
