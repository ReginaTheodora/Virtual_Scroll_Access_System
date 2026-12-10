package vsas;

/**
 * What an admin may see about a user (B1).
 * There is deliberately no password or hash field, so a screen built from
 * these can never show one.
 */
public record UserSummary(String id, String username, String fullName,
                          String email, String phone, Role role) {

    public static UserSummary of(User user) {
        return new UserSummary(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole()
        );
    }
}
