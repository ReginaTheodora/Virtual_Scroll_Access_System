package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AdminUserServiceTest {

    // fake hasher so tests don't depend on the real PBKDF2 algorithm
    private static final PasswordHasher FAKE_HASHER = new PasswordHasher() {
        @Override
        public String hash(String raw) {
            return "hashed:" + raw;
        }

        @Override
        public boolean matches(String raw, String hash) {
            return hash.equals("hashed:" + raw);
        }
    };

    private final User admin = new User("Admin One", "admin@example.com", "+61412345678",
        "A1", "admin", "hash", Role.ADMIN);
    private final User normalUser = new User("Normal User", "user@example.com", "+61412345679",
        "U1", "user", "hash", Role.USER);

    private UserManager users;
    private AdminUserService service;
    private List<User> saved;

    @BeforeEach
    void setUp() {
        users = new UserManager();
        users.addUser(admin);
        users.addUser(normalUser);

        service = new AdminUserService(users, FAKE_HASHER);
        saved = new ArrayList<>();
        service.setOnUsersChanged(saved::add);
    }

    private User create(User requester, String id, Role role) {
        return service.createUser(requester, "New Person", "new@example.com",
            "+61412345670", id, "newbie", "secret", role);
    }

    // B2: admin can create a normal user
    @Test
    void adminCanCreateUser() {
        User created = create(admin, "N1", Role.USER);

        assertEquals("N1", created.getId());
        assertEquals(Role.USER, created.getRole());
        assertEquals(created, users.findById("N1").orElseThrow());
    }

    // B2: admin can create another admin
    @Test
    void adminCanCreateAdmin() {
        User created = create(admin, "N2", Role.ADMIN);

        assertTrue(created.getRole().isAdmin());
    }

    // B2: the password is hashed before it is stored
    @Test
    void passwordIsHashed() {
        User created = create(admin, "N1", Role.USER);

        assertEquals("hashed:secret", created.getPasswordHash());
    }

    // B2: a successful create triggers the save callback
    @Test
    void createCallsSaveCallback() {
        User created = create(admin, "N1", Role.USER);

        assertEquals(List.of(created), saved);
    }

    // B2: normal users, guests and nobody logged in cannot create users
    @Test
    void nonAdminsCannotCreateUsers() {
        User guest = new User("Guest", "guest@example.com", "+61412345671",
            "G1", "guest", "hash", Role.GUEST);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> create(normalUser, "N1", Role.USER));
        assertEquals(AdminUserService.ADMINS_ONLY_MESSAGE, ex.getMessage());

        assertThrows(IllegalStateException.class, () -> create(guest, "N1", Role.USER));
        assertThrows(IllegalStateException.class, () -> create(null, "N1", Role.USER));

        assertTrue(users.findById("N1").isEmpty());
        assertTrue(saved.isEmpty());
    }

    // B2: duplicate user IDs are rejected
    @Test
    void duplicateIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> create(admin, "U1", Role.USER));
        assertTrue(saved.isEmpty());
    }

    // B2: same contact checks as registration
    @Test
    void invalidEmailIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> service.createUser(admin, "New Person", "not-an-email",
                "+61412345670", "N1", "newbie", "secret", Role.USER));
        assertTrue(users.findById("N1").isEmpty());
    }

    // B2: empty fields and empty passwords are rejected
    @Test
    void blankFieldsAreRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> service.createUser(admin, " ", "new@example.com",
                "+61412345670", "N1", "newbie", "secret", Role.USER));
        assertThrows(IllegalArgumentException.class,
            () -> service.createUser(admin, "New Person", "new@example.com",
                "+61412345670", "N1", "newbie", " ", Role.USER));
    }

    // B2: only User or Admin can be chosen, not Guest
    @Test
    void guestRoleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> create(admin, "N1", Role.GUEST));
        assertThrows(IllegalArgumentException.class, () -> create(admin, "N1", null));
    }


    // ---------- B3: Delete users ----------

    // B3: admin can delete a normal user
    @Test
    void adminCanDeleteUser() {
        User removed = service.deleteUser(admin, "U1");

        assertEquals(normalUser, removed);
        assertTrue(users.findById("U1").isEmpty());
        assertEquals(List.of(normalUser), saved);
    }

    // B3: admin can delete another admin while another admin remains
    @Test
    void adminCanDeleteAnotherAdmin() {
        create(admin, "A2", Role.ADMIN);
        saved.clear();

        service.deleteUser(admin, "A2");

        assertTrue(users.findById("A2").isEmpty());
    }

    // B3: admins cannot delete their own account
    @Test
    void adminCannotDeleteSelf() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> service.deleteUser(admin, "A1"));

        assertEquals(AdminUserService.CANNOT_DELETE_SELF_MESSAGE, ex.getMessage());
        assertTrue(users.findById("A1").isPresent());
    }

    // B3: the last admin cannot be deleted
    @Test
    void lastAdminCannotBeDeleted() {
        // a second admin tries to delete the first, then the first can't delete the second
        User admin2 = create(admin, "A2", Role.ADMIN);
        service.deleteUser(admin2, "A1");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> service.deleteUser(admin2, "A2"));

        assertEquals(AdminUserService.CANNOT_DELETE_SELF_MESSAGE, ex.getMessage());
        assertTrue(users.findById("A2").isPresent());
    }

    // B3: normal users, guests and nobody logged in cannot delete users
    @Test
    void nonAdminsCannotDeleteUsers() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> service.deleteUser(normalUser, "A1"));
        assertEquals(AdminUserService.ADMINS_ONLY_MESSAGE, ex.getMessage());

        assertThrows(IllegalStateException.class, () -> service.deleteUser(null, "U1"));

        assertTrue(users.findById("A1").isPresent());
        assertTrue(users.findById("U1").isPresent());
        assertTrue(saved.isEmpty());
    }

    // B3: empty and unknown IDs are rejected
    @Test
    void blankOrUnknownIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.deleteUser(admin, " "));
        assertThrows(IllegalArgumentException.class, () -> service.deleteUser(admin, null));
        assertThrows(IllegalArgumentException.class, () -> service.deleteUser(admin, "NOPE"));
        assertTrue(saved.isEmpty());
    }

    // B3: a deleted user can no longer be found to log in
    @Test
    void deletedUserIsGone() {
        service.deleteUser(admin, "U1");

        assertTrue(users.getUsers().stream().noneMatch(u -> u.getId().equals("U1")));
    }


    // the requesting admin must still be a registered account
    @Test
    void unregisteredAdminIsRejected() {
        User removedAdmin = new User("Old Admin", "old@example.com", "+61412345672",
            "X1", "oldadmin", "hash", Role.ADMIN);

        assertThrows(IllegalStateException.class, () -> create(removedAdmin, "N1", Role.USER));
        assertThrows(IllegalStateException.class, () -> service.deleteUser(removedAdmin, "U1"));

        assertTrue(users.findById("U1").isPresent());
        assertTrue(saved.isEmpty());
    }


    // B3: deleting a user also deletes their scrolls and stored files, but not other people's
    @Test
    void deletingUserAlsoDeletesTheirScrolls(@TempDir Path dir) throws IOException {
        ScrollManager scrolls = new ScrollManager();
        Path userFile = dir.resolve("S1.txt");
        Path adminFile = dir.resolve("S2.txt");
        Files.writeString(userFile, "user scroll");
        Files.writeString(adminFile, "admin scroll");
        scrolls.addScroll(new Scroll("S1", "User Scroll", "U1", LocalDate.of(2026, 10, 1), userFile));
        scrolls.addScroll(new Scroll("S2", "Admin Scroll", "A1", LocalDate.of(2026, 10, 1), adminFile));

        AdminUserService withScrolls = new AdminUserService(users, FAKE_HASHER, scrolls);
        int[] scrollSaves = {0};
        withScrolls.setOnScrollsChanged(() -> scrollSaves[0]++);

        assertEquals(1, withScrolls.countScrollsOwnedBy("U1"));

        withScrolls.deleteUser(admin, "U1");

        assertTrue(scrolls.findById("S1").isEmpty());
        assertFalse(Files.exists(userFile));
        assertTrue(scrolls.findById("S2").isPresent());
        assertTrue(Files.exists(adminFile));
        assertEquals(1, scrollSaves[0]);
    }

    // B3: someone who registers with a deleted user's ID does not get their scrolls
    @Test
    void reusedIdCannotTakeOverOldScrolls(@TempDir Path dir) throws IOException {
        ScrollManager scrolls = new ScrollManager();
        Path userFile = dir.resolve("S1.txt");
        Files.writeString(userFile, "user scroll");
        scrolls.addScroll(new Scroll("S1", "User Scroll", "U1", LocalDate.of(2026, 10, 1), userFile));
        AdminUserService withScrolls = new AdminUserService(users, FAKE_HASHER, scrolls);

        withScrolls.deleteUser(admin, "U1");
        users.registerUser("New Person", "new@example.com", "+61412345673",
            "U1", "newcomer", "hash");

        assertTrue(scrolls.getScrolls().stream().noneMatch(s -> s.getUploaderId().equals("U1")));
    }

    // B3: deleting a user with no scrolls does not save scrolls.txt
    @Test
    void userWithNoScrollsDoesNotTriggerScrollSave() {
        AdminUserService withScrolls = new AdminUserService(users, FAKE_HASHER, new ScrollManager());
        int[] scrollSaves = {0};
        withScrolls.setOnScrollsChanged(() -> scrollSaves[0]++);

        withScrolls.deleteUser(admin, "U1");

        assertEquals(0, withScrolls.countScrollsOwnedBy("U1"));
        assertEquals(0, scrollSaves[0]);
    }

}