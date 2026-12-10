package vsas;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class UserManager {

    private final List<User> users =
            new ArrayList<>();

    /**
     * A1 / IMP1: Register a normal user.
     * Duplicate usernames are allowed, but IDs must be unique.
     */
    public User registerUser(
            String fullName,
            String email,
            String phone,
            String id,
            String username,
            String passwordHash) {

        if (fullName.isBlank()
                || email.isBlank()
                || phone.isBlank()
                || id.isBlank()
                || username.isBlank()
                || passwordHash.isBlank()) {

            throw new IllegalArgumentException(
                    "All fields are required."
            );
        }

        // IMP2: Validate contact information
        ContactValidator.validateEmail(email);
        ContactValidator.validatePhone(phone);

        // IMP1: Only check for duplicate IDs.
        for (User user : users) {

            if (user.getId().equals(id)) {
                throw new IllegalArgumentException(
                        "ID already exists."
                );
            }
        }

        User newUser = new User(
                fullName,
                email,
                phone,
                id,
                username,
                passwordHash,
                Role.USER
        );

        users.add(newUser);

        return newUser;
    }


    /**
     * B2: Create a user with a chosen role (used by admins).
     * Uses the same checks as registration. Guests can't be created.
     */
    public User createUserWithRole(
            String fullName,
            String email,
            String phone,
            String id,
            String username,
            String passwordHash,
            Role role) {

        if (role == null || role.isGuest()) {
            throw new IllegalArgumentException("Role must be User or Admin.");
        }

        if (isBlank(fullName) || isBlank(email) || isBlank(phone)
                || isBlank(id) || isBlank(username) || isBlank(passwordHash)) {
            throw new IllegalArgumentException("All fields are required.");
        }

        // IMP2: same contact checks as registration
        ContactValidator.validateEmail(email);
        ContactValidator.validatePhone(phone);

        User newUser = new User(fullName, email, phone, id, username, passwordHash, role);

        addUser(newUser);   // rejects duplicate IDs

        return newUser;
    }

    /**
     * B3: Remove a user by their exact ID.
     * @return true if a user was removed
     */
    public boolean removeUser(String id) {
        return users.removeIf(user -> user.getId().equals(id));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * B5 / IMP1: Add an existing user object.
     * Duplicate usernames are allowed, but IDs must be unique.
     */
    public void addUser(User user) {

        Objects.requireNonNull(
                user,
                "User cannot be null."
        );

        // IMP1: Only check for duplicate IDs.
        for (User existing : users) {

            if (existing.getId()
                    .equals(user.getId())) {

                throw new IllegalArgumentException(
                        "ID already exists."
                );
            }
        }

        users.add(user);
    }

    /**
     * B5: Find a user by username.
     *
     * Note: Currently returns the first matching user.
     * Duplicate username handling for login will be
     * addressed in IMP3.
     */
    public Optional<User> findByUsername(
            String username) {

        for (User user : users) {

            if (user.getUsername()
                    .equals(username)) {

                return Optional.of(user);
            }
        }

        return Optional.empty();
    }

    // IMP3: Find a user using their unique User ID
    public Optional<User> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }

        for (User user : users) {
            if (user.getId().equals(id)) {
                return Optional.of(user);
            }
        }

        return Optional.empty();
    }

    /**
     * B5: Check whether an admin exists.
     */
    public boolean hasAdmin() {

        for (User user : users) {

            if (user.getRole() == Role.ADMIN) {
                return true;
            }
        }

        return false;
    }

    /**
     * Returns all users.
     */
    public List<User> getUsers() {
        return users;
    }

    // IMP3: Authenticate using unique User ID and password
    public Optional<User> loginUser(
            String userId,
            String password,
            PasswordHasher passwordHasher) {

        if (userId == null
                || password == null
                || passwordHasher == null
                || userId.isBlank()
                || password.isEmpty()) {

            return Optional.empty();
        }

        Optional<User> userAccount = findById(userId);

        if (userAccount.isEmpty()) {
            return Optional.empty();
        }

        User registeredUser = userAccount.get();

        if (registeredUser.getRole().isGuest()
                || registeredUser.getPasswordHash() == null) {
            return Optional.empty();
        }

        if (passwordHasher.matches(
                password,
                registeredUser.getPasswordHash())) {

            return Optional.of(registeredUser);
        }

        return Optional.empty();
    }

    /**
     * A4: Update a registered user's profile.
     * ID, username and role remain unchanged.
     */
    public void updateProfile(
            User user,
            String fullName,
            String email,
            String phone) {

        requireRegisteredUser(user);

        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || phone == null || phone.isBlank()) {

            throw new IllegalArgumentException(
                    "All profile fields are required."
            );
        }

        // IMP2: Reuse existing contact validation.
        ContactValidator.validateEmail(email);
        ContactValidator.validatePhone(phone);

        // Update only after all validation succeeds.
        user.updateProfile(fullName, email, phone);
    }

    /**
     * A4: Change a registered user's password.
     * The current password must be verified first.
     */
    public void changePassword(
            User user,
            String currentPassword,
            String newPassword,
            PasswordHasher passwordHasher) {

        requireRegisteredUser(user);

        Objects.requireNonNull(
                passwordHasher,
                "Password hasher cannot be null."
        );

        if (currentPassword == null
                || currentPassword.isEmpty()
                || newPassword == null
                || newPassword.isBlank()) {

            throw new IllegalArgumentException(
                    "Current and new passwords are required."
            );
        }

        if (user.getPasswordHash() == null
                || !passwordHasher.matches(
                        currentPassword,
                        user.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Current password is incorrect."
            );
        }

        // Store only the hashed new password.
        String newHash = passwordHasher.hash(newPassword);

        user.updatePasswordHash(newHash);
    }

    /**
     * IMP-6: Change a registered user's avatar.
     * Same rule as profile edits: normal users only.
     */
    public void updateAvatar(User user, Avatar avatar) {

        requireRegisteredUser(user);

        Objects.requireNonNull(
                avatar,
                "Avatar cannot be null."
        );

        user.updateAvatar(avatar);
    }

    /**
     * A4: Ensure the target account belongs
     * to this UserManager and is a normal user.
     */
    private void requireRegisteredUser(User user) {

        if (user == null
                || user.getRole() != Role.USER
                || users.stream().noneMatch(
                        registered -> registered == user)) {

            throw new IllegalArgumentException(
                    "A registered user account is required."
            );
        }
    }
}
