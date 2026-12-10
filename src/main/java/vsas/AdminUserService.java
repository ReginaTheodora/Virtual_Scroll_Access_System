package vsas;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * B2/B3: lets an admin create and delete user accounts.
 * Guests and normal users are refused.
 */
public class AdminUserService {

    public static final String ADMINS_ONLY_MESSAGE = "Only admins can manage users.";
    public static final String CANNOT_DELETE_SELF_MESSAGE = "You cannot delete your own account.";
    public static final String LAST_ADMIN_MESSAGE = "You cannot delete the last admin.";

    private final UserManager users;
    private final PasswordHasher hasher;
    private final ScrollManager scrolls;

    // callback for saving users.txt after a change
    private Consumer<User> onUsersChanged = user -> {};

    // B3: callback for saving scrolls.txt after a deleted user's scrolls are removed
    private Runnable onScrollsChanged = () -> {};

    public AdminUserService(UserManager users, PasswordHasher hasher) {
        this(users, hasher, new ScrollManager());
    }

    public AdminUserService(UserManager users, PasswordHasher hasher, ScrollManager scrolls) {
        this.users = Objects.requireNonNull(users, "users");
        this.hasher = Objects.requireNonNull(hasher, "hasher");
        this.scrolls = Objects.requireNonNull(scrolls, "scrolls");
    }

    public void setOnUsersChanged(Consumer<User> callback) {
        this.onUsersChanged = Objects.requireNonNull(callback, "callback");
    }

    public void setOnScrollsChanged(Runnable callback) {
        this.onScrollsChanged = Objects.requireNonNull(callback, "callback");
    }

    /**
     * B2: creates a new user or admin.
     * @throws IllegalStateException    if the requester is not an admin
     * @throws IllegalArgumentException if a field is invalid, the ID is taken,
     *                                  or the role is not User/Admin
     */
    public User createUser(
            User admin,
            String fullName,
            String email,
            String phone,
            String id,
            String username,
            String password,
            Role role) {

        requireAdmin(admin);

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("All fields are required.");
        }

        // passwords are always hashed before they are stored
        User created = users.createUserWithRole(
                trim(fullName), trim(email), trim(phone),
                trim(id), trim(username),
                hasher.hash(password),
                role
        );

        onUsersChanged.accept(created);
        return created;
    }

    /** B3: how many scrolls belong to this user (shown in the delete confirmation). */
    public int countScrollsOwnedBy(String userId) {
        return scrollsOwnedBy(userId == null ? "" : userId.trim()).size();
    }

    /**
     * B3: deletes another user's account and all of their scrolls.
     * Their scrolls are removed too, so nobody who later registers with
     * the same user ID can take them over.
     * @throws IllegalStateException    if the requester is not an admin,
     *                                  or a scroll file cannot be deleted
     * @throws IllegalArgumentException if the ID is empty or unknown, the admin
     *                                  tries to delete themselves, or it is the last admin
     */
    public User deleteUser(User admin, String userId) {
        requireAdmin(admin);

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be empty.");
        }

        User target = users.findById(userId.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "User not found: " + userId.trim()));

        // admins can only delete *other* users (IDs are case-sensitive)
        if (target.getId().equals(admin.getId())) {
            throw new IllegalArgumentException(CANNOT_DELETE_SELF_MESSAGE);
        }

        // always keep at least one admin, so the admin features stay reachable
        if (target.getRole().isAdmin() && countAdmins() <= 1) {
            throw new IllegalArgumentException(LAST_ADMIN_MESSAGE);
        }

        // delete the user's stored scroll files first; if one fails, keep the user
        List<Scroll> owned = scrollsOwnedBy(target.getId());
        for (Scroll scroll : owned) {
            try {
                Files.deleteIfExists(scroll.getStoredFile());
            } catch (IOException ex) {
                throw new IllegalStateException(
                        "Could not delete the file for scroll " + scroll.getId()
                                + ". The user was not deleted.", ex);
            }
        }

        for (Scroll scroll : owned) {
            scrolls.removeScroll(scroll.getId());
        }

        users.removeUser(target.getId());

        if (!owned.isEmpty()) {
            onScrollsChanged.run();
        }
        onUsersChanged.accept(target);
        return target;
    }

    private List<Scroll> scrollsOwnedBy(String userId) {
        return scrolls.getScrolls().stream()
                .filter(scroll -> scroll.getUploaderId().equals(userId))
                .toList();
    }

    private long countAdmins() {
        return users.getUsers().stream()
                .filter(user -> user.getRole().isAdmin())
                .count();
    }

    // the requester must be an admin who still has an account
    // (e.g. a deleted admin who is still logged in can't keep managing users)
    private void requireAdmin(User user) {
        if (user == null
                || !user.getRole().isAdmin()
                || users.findById(user.getId()).isEmpty()) {
            throw new IllegalStateException(ADMINS_ONLY_MESSAGE);
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}