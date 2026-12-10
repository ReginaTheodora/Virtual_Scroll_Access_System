
package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DefaultAdminInitializerTest {

    // =========================
    // Test Helpers
    // =========================

    /**
     * Stand-in for A3's real password hasher.
     * Keeps these tests independent of the actual hashing implementation.
     */
    private static class FakeHasher implements PasswordHasher {

        @Override
        public String hash(String raw) {
            return "hashed:" + raw;
        }

        @Override
        public boolean matches(String raw, String hash) {
            return hash(raw).equals(hash);
        }
    }

    private UserManager users;
    private ByteArrayOutputStream output;
    private DefaultAdminInitializer initializer;

    // =========================
    // Test Setup
    // =========================

    @BeforeEach
    void setUp() {
        users = new UserManager();
        output = new ByteArrayOutputStream();

        initializer = new DefaultAdminInitializer(
                users,
                new FakeHasher(),
                new PrintStream(output)
        );
    }

    private long adminCount() {
        return users.getUsers()
                .stream()
                .filter(u -> u.getRole().isAdmin())
                .count();
    }

    // =========================
    // B: Admin Initialization
    // =========================

    @Test
    void createsAdminOnFirstRun() {
        assertTrue(initializer.ensureDefaultAdmin());

        User admin = users.findByUsername(
                DefaultAdminInitializer.ADMIN_USERNAME
        ).orElseThrow();

        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(DefaultAdminInitializer.ADMIN_ID, admin.getId());
        assertEquals(
                DefaultAdminInitializer.ADMIN_FULL_NAME,
                admin.getFullName()
        );
        assertEquals(1, adminCount());
    }

    @Test
    void createsAdminWhenOnlyNormalUsersExist() {
        // IMP2: Use a valid international phone number.
        users.registerUser(
                "Alice",
                "a@b.com",
                "+61412345678",
                "U1",
                "alice",
                "h"
        );

        assertTrue(initializer.ensureDefaultAdmin());
        assertEquals(1, adminCount());
    }

    @Test
    void passwordIsStoredHashed() {
        initializer.ensureDefaultAdmin();

        User admin = users.findByUsername(
                DefaultAdminInitializer.ADMIN_USERNAME
        ).orElseThrow();

        assertNotEquals(
                DefaultAdminInitializer.ADMIN_PASSWORD,
                admin.getPasswordHash()
        );

        assertEquals(
                "hashed:admin",
                admin.getPasswordHash()
        );
    }

    @Test
    void doesNothingWhenAnAdminAlreadyExists() {
        users.addUser(
                new User(
                        "Boss",
                        "",
                        "",
                        "A9",
                        "boss",
                        "h",
                        Role.ADMIN
                )
        );

        assertFalse(initializer.ensureDefaultAdmin());
        assertEquals(1, users.getUsers().size());

        assertTrue(
                users.findByUsername(
                        DefaultAdminInitializer.ADMIN_USERNAME
                ).isEmpty()
        );

        assertEquals("", output.toString());
    }

    @Test
    void neverDuplicatesAdminOnLaterRuns() {
        assertTrue(initializer.ensureDefaultAdmin());
        assertFalse(initializer.ensureDefaultAdmin());
        assertFalse(initializer.ensureDefaultAdmin());

        assertEquals(1, adminCount());
        assertEquals(1, users.getUsers().size());
    }

    @Test
    void printsCredentialsOnlyWhenCreated() {
        initializer.ensureDefaultAdmin();
        initializer.ensureDefaultAdmin();

        String printed = output.toString();

        assertTrue(
                printed.contains(
                        "Username: admin, Password: admin"
                )
        );

        assertEquals(
                printed.indexOf("Default admin"),
                printed.lastIndexOf("Default admin")
        );
    }

    // =========================
    // IMP2: Contact Validation
    // =========================

    @Test
    void normalUserCalledAdminDoesNotBlockTheAdmin() {
        // Usernames may repeat (IMP-1); only the user ID must be unique
        users.registerUser(
                "Al",
                "a@b.com",
                "+61412345678",
                "U1",
                DefaultAdminInitializer.ADMIN_USERNAME,
                "h"
        );

        assertTrue(initializer.ensureDefaultAdmin());

        assertTrue(users.hasAdmin());
        assertEquals(2, users.getUsers().size());
    }

    @Test
    void failsIfAnotherUserAlreadyHasAdminId() {
        // Valid phone number ensures this test reaches
        // the duplicate admin ID check.
        users.registerUser(
                "Al",
                "a@b.com",
                "+61412345678",
                DefaultAdminInitializer.ADMIN_ID,
                "al",
                "h"
        );

        IllegalStateException e = assertThrows(
                IllegalStateException.class,
                () -> initializer.ensureDefaultAdmin()
        );

        assertTrue(e.getMessage().contains("user ID 'admin'"));
        assertFalse(users.hasAdmin());
    }

    // =========================
    // Constructor Validation
    // =========================

    @Test
    void constructorRejectsNulls() {
        PrintStream out = new PrintStream(output);
        PasswordHasher hasher = new FakeHasher();

        assertThrows(
                NullPointerException.class,
                () -> new DefaultAdminInitializer(
                        null, hasher, out
                )
        );

        assertThrows(
                NullPointerException.class,
                () -> new DefaultAdminInitializer(
                        users, null, out
                )
        );

        assertThrows(
                NullPointerException.class,
                () -> new DefaultAdminInitializer(
                        users, hasher, null
                )
        );
    }
}