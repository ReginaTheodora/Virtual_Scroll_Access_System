package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vsas.AdminUserService;
import vsas.PasswordHasher;
import vsas.Role;
import vsas.User;
import vsas.UserManager;

class CreateUserTabTest {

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

    private UserManager users;
    private int refreshCount;

    @BeforeEach
    void setUp() {
        users = new UserManager();
        users.addUser(admin);
        refreshCount = 0;
    }

    private CreateUserTab tabFor(User requester) {
        return new CreateUserTab(
            new AdminUserService(users, FAKE_HASHER),
            () -> requester,
            () -> refreshCount++
        );
    }

    private void fillForm(CreateUserTab tab, String id, Role role) {
        tab.fullNameField.setText("New Person");
        tab.emailField.setText("new@example.com");
        tab.phoneField.setText("+61412345670");
        tab.idField.setText(id);
        tab.usernameField.setText("newbie");
        tab.passwordField.setText("secret");
        tab.roleBox.setSelectedItem(role);
    }

    // B2: a valid form creates the user, clears the form and refreshes the Users tab
    @Test
    void validFormCreatesUserClearsFieldsAndRefreshes() {
        CreateUserTab tab = tabFor(admin);
        fillForm(tab, "N1", Role.ADMIN);

        String message = tab.submit();

        assertTrue(message.startsWith("Created"));
        assertEquals(Role.ADMIN, users.findById("N1").orElseThrow().getRole());
        assertEquals("", tab.idField.getText());
        assertEquals(Role.USER, tab.roleBox.getSelectedItem());
        assertEquals(1, refreshCount);
    }

    // B2: an invalid form shows an error and keeps what the admin typed
    @Test
    void invalidFormShowsErrorAndKeepsInput() {
        CreateUserTab tab = tabFor(admin);
        fillForm(tab, "A1", Role.USER);   // ID already taken

        String message = tab.submit();

        assertTrue(message.startsWith("Could not create user"));
        assertEquals("A1", tab.idField.getText());
        assertEquals(0, refreshCount);
    }

    // B2: a normal user gets an error message instead of creating a user
    @Test
    void nonAdminGetsErrorMessage() {
        User normal = new User("Normal User", "user@example.com", "+61412345679",
            "U1", "user", "hash", Role.USER);
        users.addUser(normal);
        CreateUserTab tab = tabFor(normal);
        fillForm(tab, "N1", Role.USER);

        String message = tab.submit();

        assertTrue(message.contains(AdminUserService.ADMINS_ONLY_MESSAGE));
        assertTrue(users.findById("N1").isEmpty());
    }

    // B2: the tab has a panel to add to the Admin Panel
    @Test
    void hasPanel() {
        assertNotNull(tabFor(admin).getPanel());
    }
}