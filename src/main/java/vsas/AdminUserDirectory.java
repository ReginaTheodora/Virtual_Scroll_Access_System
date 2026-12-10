package vsas;

import java.util.List;
import java.util.Objects;

/**
 * Lets an admin see every user account (B1). Guests and normal users are refused.
 */
public class AdminUserDirectory {

    public static final String ADMINS_ONLY_MESSAGE = "Only admins can view all users.";

    private final UserManager users;

    public AdminUserDirectory(UserManager users) {
        this.users = Objects.requireNonNull(users, "users");
    }

    /**
     * @return a summary of every user, in the order they were added
     * @throws IllegalStateException if the requester is not an admin
     */
    public List<UserSummary> listUsers(User requester) {
        if (requester == null || !requester.getRole().isAdmin()) {
            throw new IllegalStateException(ADMINS_ONLY_MESSAGE);
        }
        return users.getUsers().stream()
                .map(UserSummary::of)
                .toList();
    }
}
