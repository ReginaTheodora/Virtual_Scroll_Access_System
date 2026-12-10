package vsas;

import java.util.Optional;

/**
 * Messages for the login form (IMP-5). Blank fields get a specific message;
 * a wrong ID and a wrong password get the same message, so nobody can use the
 * login form to find out which user IDs exist.
 */
public final class LoginMessages {

    public static final String MISSING_BOTH = "Please enter your user ID and password.";
    public static final String MISSING_USER_ID = "Please enter your user ID.";
    public static final String MISSING_PASSWORD = "Please enter your password.";
    public static final String INVALID_CREDENTIALS = "Invalid user ID or password.";

    private LoginMessages() {
    }

    /**
     * @return a message saying what is missing, or empty if both are filled in.
     *         Spaces alone don't count as a user ID; a password is only missing if empty,
     *         because spaces can be part of a password.
     */
    public static Optional<String> missingFields(String userId, String password) {
        boolean noUserId = userId == null || userId.isBlank();
        boolean noPassword = password == null || password.isEmpty();

        if (noUserId && noPassword) {
            return Optional.of(MISSING_BOTH);
        }
        if (noUserId) {
            return Optional.of(MISSING_USER_ID);
        }
        if (noPassword) {
            return Optional.of(MISSING_PASSWORD);
        }
        return Optional.empty();
    }
}
