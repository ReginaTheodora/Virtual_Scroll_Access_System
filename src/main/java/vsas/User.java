package vsas;

import java.util.Objects;

/**
 * A person using the system: a guest, a normal user or an admin.
 * The password is only ever stored as a hash, never as plain text.
 */
public class User {

    private String fullName;
    private String email;
    private String phone;
    private String id;
    private String username;
    private String passwordHash;
    private Role role;
    private Avatar avatar = Avatar.DEFAULT;   // IMP-6: optional, so DEFAULT if never chosen

    /** A normal registered user (A1). */
    public User(String fullName, String email, String phone,
                String id, String username, String passwordHash) {
        this(fullName, email, phone, id, username, passwordHash, Role.USER);
    }

    /** A user with a specific role, e.g. the default admin (B5) or a guest. */
    public User(String fullName, String email, String phone,
                String id, String username, String passwordHash, Role role) {

        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.id = Objects.requireNonNull(id, "id");
        this.username = Objects.requireNonNull(username, "username");
        this.passwordHash = passwordHash;   // null for guests, who have no password
        this.role = Objects.requireNonNull(role, "role");
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public Avatar getAvatar() {
        return avatar;
    }
    
    // A4: Update permitted profile fields.
    void updateProfile(
            String fullName,
            String email,
            String phone) {

        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
    }

    // IMP-6: Change the chosen avatar.
    void updateAvatar(Avatar avatar) {
        this.avatar = Objects.requireNonNull(
                avatar,
                "Avatar cannot be null."
        );
    }

    // A4: Store only the new password hash.
    void updatePasswordHash(String passwordHash) {
        this.passwordHash = Objects.requireNonNull(
                passwordHash,
                "Password hash cannot be null."
        );
    }
}
