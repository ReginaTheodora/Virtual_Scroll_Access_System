package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdminUserDirectoryTest {

    private UserManager users;
    private AdminUserDirectory directory;
    private User admin;
    private User alice;

    @BeforeEach
    void setUp() {
        users = new UserManager();
        admin = new User("Administrator", "", "", "admin", "admin", "secret-hash", Role.ADMIN);
        users.addUser(admin);
        alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "alice-hash");
        users.registerUser("Bob Jones", "bob@email.com", "+61412345679", "U2", "bob", "bob-hash");
        directory = new AdminUserDirectory(users);
    }

    @Test
    void adminSeesEveryUserWithAllVisibleDetails() {
        List<UserSummary> list = directory.listUsers(admin);

        assertEquals(3, list.size());
        assertEquals(
                new UserSummary("U1", "alice", "Alice Smith", "alice@email.com", "+61412345678", Role.USER),
                list.get(1)
        );
        assertEquals(List.of("admin", "U1", "U2"), list.stream().map(UserSummary::id).toList());
    }

    @Test
    void summariesNeverContainPasswordHashes() {
        for (UserSummary summary : directory.listUsers(admin)) {
            assertFalse(summary.toString().contains("hash"), summary.toString());
        }
    }

    @Test
    void summaryTypeHasNoPasswordField() {
        List<String> fields = Arrays.stream(UserSummary.class.getRecordComponents())
                .map(RecordComponent::getName)
                .toList();

        assertEquals(List.of("id", "username", "fullName", "email", "phone", "role"), fields);
    }

    @Test
    void normalUserIsRefused() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> directory.listUsers(alice));

        assertEquals(AdminUserDirectory.ADMINS_ONLY_MESSAGE, e.getMessage());
    }

    @Test
    void guestIsRefused() {
        User guest = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);

        assertThrows(IllegalStateException.class, () -> directory.listUsers(guest));
    }

    @Test
    void nobodyLoggedInIsRefused() {
        assertThrows(IllegalStateException.class, () -> directory.listUsers(null));
    }

    @Test
    void listIsReadOnlyAndUpToDate() {
        List<UserSummary> before = directory.listUsers(admin);
        users.registerUser("Carol King", "carol@email.com", "+61412345670", "U3", "carol", "carol-hash");

        assertEquals(3, before.size());
        assertEquals(4, directory.listUsers(admin).size());
        assertThrows(UnsupportedOperationException.class, () -> before.add(before.get(0)));
    }

    @Test
    void rejectsNullUserManager() {
        assertThrows(NullPointerException.class, () -> new AdminUserDirectory(null));
    }
}
