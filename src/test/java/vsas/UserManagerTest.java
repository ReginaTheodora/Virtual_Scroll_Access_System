
package vsas;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserManagerTest {

    // =========================
    // A1 / IMP1: User Registration
    // =========================

    @Test
    void registerUserSuccessfully() {
        UserManager manager = new UserManager();

        User user = manager.registerUser(
                "Jeonglan Sim",
                "test@email.com",
                "+61412345678",
                "ID001",
                "jeonglan",
                "hashedPassword"
        );

        assertEquals("Jeonglan Sim", user.getFullName());
        assertEquals("test@email.com", user.getEmail());
        assertEquals("+61412345678", user.getPhone());
        assertEquals("ID001", user.getId());
        assertEquals("jeonglan", user.getUsername());
        assertEquals("hashedPassword", user.getPasswordHash());
        assertEquals(1, manager.getUsers().size());
    }

    @Test
    void duplicateIdIsRejected() {
        UserManager manager = new UserManager();

        manager.registerUser(
                "User One", "one@email.com", "+61412345678",
                "ID001", "user1", "hash1"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User Two", "two@email.com", "+14155552671",
                        "ID001", "user2", "hash2"
                )
        );

        assertEquals("ID already exists.", exception.getMessage());
        assertEquals(1, manager.getUsers().size());
    }

    // IMP1: Duplicate usernames are allowed.
    @Test
    void duplicateUsernameIsAllowed() {
        UserManager manager = new UserManager();

        User firstUser = manager.registerUser(
                "User One",
                "one@email.com",
                "+61411111111",
                "ID001",
                "user1",
                "hash1"
        );

        User secondUser = manager.registerUser(
                "User Two",
                "two@email.com",
                "+61422222222",
                "ID002",
                "user1",
                "hash2"
        );

        assertEquals("user1", firstUser.getUsername());
        assertEquals("user1", secondUser.getUsername());

        assertNotEquals(
                firstUser.getId(),
                secondUser.getId()
        );

        assertEquals(2, manager.getUsers().size());
    }

    // IMP1: Same ID and same username must still be rejected.
    @Test
    void duplicateIdAndUsernameIsRejected() {
        UserManager manager = new UserManager();

        manager.registerUser(
                "User One", "one@email.com", "+61412345678",
                "ID001", "user1", "hash1"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User Two",
                        "two@email.com",
                        "+14155552671",
                        "ID001",
                        "user1",
                        "hash2"
                )
        );

        assertEquals("ID already exists.", exception.getMessage());
        assertEquals(1, manager.getUsers().size());
    }

    @Test
    void blankFullNameIsRejected() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "", "test@email.com", "+61412345678",
                        "ID001", "user", "hash"
                )
        );
    }

    @Test
    void blankEmailIsRejected() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "", "+61412345678",
                        "ID001", "user", "hash"
                )
        );
    }

    @Test
    void blankPhoneIsRejected() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "test@email.com", "",
                        "ID001", "user", "hash"
                )
        );
    }

    @Test
    void blankIdIsRejected() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "test@email.com", "+61412345678",
                        "", "user", "hash"
                )
        );
    }

    @Test
    void blankUsernameIsRejected() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "test@email.com", "+61412345678",
                        "ID001", "", "hash"
                )
        );
    }

    @Test
    void blankPasswordHashIsRejected() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "test@email.com", "+61412345678",
                        "ID001", "user", ""
                )
        );
    }

    @Test
    void secondDifferentUserCanRegisterSuccessfully() {
        UserManager manager = new UserManager();

        manager.registerUser(
                "User One", "one@email.com", "+61412345678",
                "ID001", "user1", "hash1"
        );

        manager.registerUser(
                "User Two", "two@email.com", "+14155552671",
                "ID002", "user2", "hash2"
        );

        assertEquals(2, manager.getUsers().size());
    }

    // =========================
    // B5 / IMP1 / IMP3 : addUser, findByUsername, hasAdmin
    // =========================

    private static User user(
            String id,
            String username,
            Role role) {

        return new User(
                "Full Name",
                "a@b.com",
                "+61412345678",
                id,
                username,
                "h",
                role
        );
    }

    @Test
    void startsEmpty() {
        UserManager manager = new UserManager();

        assertTrue(manager.getUsers().isEmpty());
        assertFalse(manager.hasAdmin());
    }

    @Test
    void registeredUsersAreNormalUsers() {
        UserManager manager = new UserManager();

        User user = manager.registerUser(
                "A", "a@b.com", "+61412345678",
                "ID001", "alice", "h"
        );

        assertEquals(Role.USER, user.getRole());
        assertFalse(manager.hasAdmin());
    }

    @Test
    void addedUserCanBeFoundByUsername() {
        UserManager manager = new UserManager();

        User alice = user("U1", "alice", Role.USER);

        manager.addUser(alice);

        assertEquals(
                alice,
                manager.findByUsername("alice").orElseThrow()
        );

        assertTrue(manager.findByUsername("bob").isEmpty());
    }

    // IMP3: Ensure unique User IDs identify the correct account,
    @Test
    void findByIdShouldReturnCorrectUser() {
        UserManager manager = new UserManager();

        User firstUser = user("U001", "sharedname", Role.USER);
        User secondUser = user("U002", "sharedname", Role.USER);

        manager.addUser(firstUser);
        manager.addUser(secondUser);

        assertSame(
                firstUser,
                manager.findById("U001").orElseThrow()
        );

        assertSame(
                secondUser,
                manager.findById("U002").orElseThrow()
        );

        assertTrue(manager.findById("U999").isEmpty());
        assertTrue(manager.findById(null).isEmpty());
        assertTrue(manager.findById(" ").isEmpty());
    }


    // IMP1: addUser must still reject duplicate IDs.
    @Test
    void addUserRejectsDuplicateId() {
        UserManager manager = new UserManager();

        manager.registerUser(
                "A", "a@b.com", "+61412345678",
                "ID001", "alice", "h"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.addUser(
                        user("ID001", "bob", Role.ADMIN)
                )
        );

        assertEquals(1, manager.getUsers().size());
    }

    // IMP1: addUser must allow duplicate usernames.
    @Test
    void addUserAllowsDuplicateUsername() {
        UserManager manager = new UserManager();

        manager.registerUser(
                "A",
                "a@b.com",
                "+61400000000",
                "ID001",
                "alice",
                "h"
        );

        manager.addUser(
                user(
                        "ID002",
                        "alice",
                        Role.ADMIN
                )
        );

        assertEquals(2, manager.getUsers().size());

        assertEquals(
                "alice",
                manager.getUsers().get(0).getUsername()
        );

        assertEquals(
                "alice",
                manager.getUsers().get(1).getUsername()
        );

        assertNotEquals(
                manager.getUsers().get(0).getId(),
                manager.getUsers().get(1).getId()
        );
    }

    @Test
    void cannotAddNullUser() {
        UserManager manager = new UserManager();

        assertThrows(
                NullPointerException.class,
                () -> manager.addUser(null)
        );
    }

    @Test
    void hasAdminOnlyWhenAnAdminExists() {
        UserManager manager = new UserManager();

        manager.addUser(user("U1", "alice", Role.USER));

        assertFalse(manager.hasAdmin());

        manager.addUser(user("A1", "boss", Role.ADMIN));

        assertTrue(manager.hasAdmin());
    }

// =========================
// A2 / IMP3: User Login with Unique User ID
// =========================

    @Test
    void loginWithCorrectPassword() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        String hashedPassword = hasher.hash("password123");

        manager.registerUser(
                "Adeline", "adel@email.com", "+61412345678",
                "U001", "adeline", hashedPassword
        );

        assertTrue(
                manager.loginUser(
                        "U001", "password123", hasher
                ).isPresent()
        );
    }

    @Test
    void loginWithWrongPassword() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        String hashedPassword = hasher.hash("password123");

        manager.registerUser(
                "Adeline", "adel@email.com", "+61412345678",
                "U001", "adeline", hashedPassword
        );

        assertTrue(
                manager.loginUser(
                        "U001", "wrongpassword", hasher
                ).isEmpty()
        );
    }

    @Test
    void loginWithWrongUserId() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        String hashedPassword = hasher.hash("password123");

        manager.registerUser(
                "Adeline", "adel@email.com", "+61412345678",
                "U001", "adeline", hashedPassword
        );

        assertTrue(
                manager.loginUser(
                        "UNKNOWN", "password123", hasher
                ).isEmpty()
        );
    }

    @Test
    void loginWithEmptyFields() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        assertTrue(manager.loginUser("", "password123", hasher).isEmpty());
        assertTrue(manager.loginUser("U001", "", hasher).isEmpty());
        assertTrue(manager.loginUser(null, "password123", hasher).isEmpty());
        assertTrue(manager.loginUser("U001", null, hasher).isEmpty());
        assertTrue(manager.loginUser("U001", "password123", null).isEmpty());
        assertTrue(manager.loginUser("   ", "password123", hasher).isEmpty());
    }

    @Test
    void guestCannotLogin() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        User guest = new User(
                "Guest", "", "", "G001",
                "guest", null, Role.GUEST
        );

        manager.addUser(guest);

        assertTrue(
                manager.loginUser(
                        "G001", "password123", hasher
                ).isEmpty()
        );
    }

    // =========================
    // IMP3: Duplicate Username Authentication
    // =========================

    @Test
    void duplicateUsernamesShouldLoginToCorrectAccount() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        User firstUser = manager.registerUser(
                "Adeline",
                "adeline@example.com",
                "+61412345678",
                "U001",
                "sharedname",
                hasher.hash("password123")
        );

        User secondUser = manager.registerUser(
                "Regina",
                "regina@example.com",
                "+61487654321",
                "U002",
                "sharedname",
                hasher.hash("password123")
        );

        assertSame(
                firstUser,
                manager.loginUser(
                        "U001", "password123", hasher
                ).orElseThrow()
        );

        assertSame(
                secondUser,
                manager.loginUser(
                        "U002", "password123", hasher
                ).orElseThrow()
        );

        // Username alone must not authenticate an account
        assertTrue(
                manager.loginUser(
                        "sharedname", "password123", hasher
                ).isEmpty()
        );
    }

    @Test
    void wrongAccountPasswordShouldBeRejected() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        manager.registerUser(
                "Adeline",
                "adeline@example.com",
                "+61412345678",
                "U001",
                "sharedname",
                hasher.hash("passwordA")
        );

        manager.registerUser(
                "Regina",
                "regina@example.com",
                "+61487654321",
                "U002",
                "sharedname",
                hasher.hash("passwordB")
        );

        // U002 must not accept U001's password
        assertTrue(
                manager.loginUser(
                        "U002", "passwordA", hasher
                ).isEmpty()
        );

        // U001 must not accept U002's password
        assertTrue(
                manager.loginUser(
                        "U001", "passwordB", hasher
                ).isEmpty()
        );

        // Correct credentials must still work
        assertEquals(
                "U002",
                manager.loginUser(
                        "U002", "passwordB", hasher
                ).orElseThrow().getId()
        );
    }


    // =========================
    // IMP2: Email Validation
    // =========================

    @Test
    void validEmailFormatsAreAccepted() {
        UserManager manager = new UserManager();

        manager.registerUser(
                "User One", "user@example.com", "+61412345678",
                "ID001", "user1", "hash"
        );

        manager.registerUser(
                "User Two", "first.last+tag@example.com",
                "+14155552671", "ID002", "user2", "hash"
        );

        assertEquals(2, manager.getUsers().size());
    }

    @Test
    void emailWithoutAtSymbolIsRejected() {
        UserManager manager = new UserManager();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "userexample.com", "+61412345678",
                        "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Invalid email address format.",
                exception.getMessage()
        );

        assertTrue(manager.getUsers().isEmpty());
    }

    @Test
    void emailWithMultipleAtSymbolsIsRejected() {
        UserManager manager = new UserManager();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "user@@example.com", "+61412345678",
                        "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Invalid email address format.",
                exception.getMessage()
        );
    }

    @Test
    void emailWithoutValidDomainIsRejected() {
        UserManager manager = new UserManager();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "user@example", "+61412345678",
                        "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Invalid email address format.",
                exception.getMessage()
        );
    }

    @Test
    void emailWithWhitespaceIsRejected() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "user name@example.com",
                        "+61412345678", "ID001", "user", "hash"
                )
        );
    }

    @Test
    void emailExceedingMaximumLengthIsRejected() {
        UserManager manager = new UserManager();

        String email = "a".repeat(245) + "@example.com";

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", email, "+61412345678",
                        "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Email address exceeds maximum length.",
                exception.getMessage()
        );
    }

    // =========================
    // IMP2: International Phone Validation
    // =========================

    @Test
    void validInternationalPhoneNumbersAreAccepted() {
        UserManager manager = new UserManager();

        manager.registerUser(
                "Australian User", "au@example.com",
                "+61412345678", "AU001", "australian", "hash"
        );

        manager.registerUser(
                "Korean User", "kr@example.com",
                "+821012345678", "KR001", "korean", "hash"
        );

        manager.registerUser(
                "American User", "us@example.com",
                "+14155552671", "US001", "american", "hash"
        );

        assertEquals(3, manager.getUsers().size());
    }

    @Test
    void phoneWithoutCountryCodeIsRejected() {
        UserManager manager = new UserManager();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "user@example.com", "0412345678",
                        "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Phone number must use international format, "
                        + "e.g. +61412345678.",
                exception.getMessage()
        );

        assertTrue(manager.getUsers().isEmpty());
    }

    @Test
    void phoneWithInvalidCountryCodeIsRejected() {
        UserManager manager = new UserManager();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "user@example.com",
                        "+999123456789", "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Invalid international phone number.",
                exception.getMessage()
        );
    }

    @Test
    void phoneWithSpacesIsRejected() {
        UserManager manager = new UserManager();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "user@example.com",
                        "+61 412 345 678", "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Phone number must use international format, "
                        + "e.g. +61412345678.",
                exception.getMessage()
        );
    }

    @Test
    void phoneWithIncorrectNationalPrefixIsRejected() {
        UserManager manager = new UserManager();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "user@example.com",
                        "+610412345678", "ID001", "user", "hash"
                )
        );

        assertEquals(
                "Invalid international phone number.",
                exception.getMessage()
        );
    }

    @Test
    void invalidContactInformationDoesNotCreateUser() {
        UserManager manager = new UserManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "invalid-email",
                        "+61412345678", "ID001", "user", "hash"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.registerUser(
                        "User", "valid@example.com",
                        "123456", "ID002", "user2", "hash"
                )
        );

        assertTrue(manager.getUsers().isEmpty());
    }

    // =========================
    // A4: Update Profile & Password
    // =========================

    @Test
    void updateProfileSuccessfully() {
        UserManager manager = new UserManager();

        User user = manager.registerUser(
                "Original Name", "old@example.com",
                "+61412345678", "ID001", "alice", "hash"
        );

        manager.updateProfile(
                user, "Updated Name",
                "new@example.com", "+821012345678"
        );

        assertEquals("Updated Name", user.getFullName());
        assertEquals("new@example.com", user.getEmail());
        assertEquals("+821012345678", user.getPhone());

        // Immutable account fields must remain unchanged.
        assertEquals("ID001", user.getId());
        assertEquals("alice", user.getUsername());
        assertEquals(Role.USER, user.getRole());
    }

    @Test
    void updateProfileRejectsInvalidEmailWithoutChangingData() {
        UserManager manager = new UserManager();

        User user = manager.registerUser(
                "Original Name", "old@example.com",
                "+61412345678", "ID001", "alice", "hash"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.updateProfile(
                        user, "Updated Name",
                        "invalid-email", "+821012345678"
                )
        );

        assertEquals("Original Name", user.getFullName());
        assertEquals("old@example.com", user.getEmail());
        assertEquals("+61412345678", user.getPhone());
    }

    @Test
    void updateProfileRejectsInvalidPhone() {
        UserManager manager = new UserManager();

        User user = manager.registerUser(
                "Original Name", "old@example.com",
                "+61412345678", "ID001", "alice", "hash"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.updateProfile(
                        user, "Updated Name",
                        "new@example.com", "0412345678"
                )
        );

        assertEquals("old@example.com", user.getEmail());
        assertEquals("+61412345678", user.getPhone());
    }

    @Test
    void updateProfileRejectsBlankFields() {
        UserManager manager = new UserManager();

        User user = manager.registerUser(
                "Original Name", "old@example.com",
                "+61412345678", "ID001", "alice", "hash"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.updateProfile(
                        user, "", "new@example.com",
                        "+61412345678"
                )
        );

        assertEquals("Original Name", user.getFullName());
    }

    @Test
    void changePasswordSuccessfully() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        User user = manager.registerUser(
                "Alice", "alice@example.com",
                "+61412345678", "ID001", "alice",
                hasher.hash("oldPassword123")
        );

        manager.changePassword(
                user, "oldPassword123",
                "newPassword456", hasher
        );

        assertTrue(
                hasher.matches(
                        "newPassword456",
                        user.getPasswordHash()
                )
        );

        assertFalse(
                hasher.matches(
                        "oldPassword123",
                        user.getPasswordHash()
                )
        );

        assertNotEquals(
                "newPassword456",
                user.getPasswordHash()
        );
    }

    @Test
    void changePasswordRejectsIncorrectCurrentPassword() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        User user = manager.registerUser(
                "Alice", "alice@example.com",
                "+61412345678", "ID001", "alice",
                hasher.hash("oldPassword123")
        );

        String originalHash = user.getPasswordHash();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.changePassword(
                        user, "wrongPassword",
                        "newPassword456", hasher
                )
        );

        assertEquals(originalHash, user.getPasswordHash());
    }

    @Test
    void changePasswordRejectsBlankNewPassword() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        User user = manager.registerUser(
                "Alice", "alice@example.com",
                "+61412345678", "ID001", "alice",
                hasher.hash("oldPassword123")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.changePassword(
                        user, "oldPassword123", " ", hasher
                )
        );
    }

    @Test
    void guestCannotUpdateProfileOrPassword() {
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        User guest = new User(
                "Guest", "", "", "G001",
                "guest", null, Role.GUEST
        );

        manager.addUser(guest);

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.updateProfile(
                        guest, "New Name",
                        "guest@example.com", "+61412345678"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.changePassword(
                        guest, "oldPassword",
                        "newPassword", hasher
                )
        );
    }
}