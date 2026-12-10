
package vsas.gui;

import org.junit.jupiter.api.Test;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import vsas.PBKDF2PasswordHasher;
import vsas.PasswordHasher;
import vsas.User;
import vsas.UserManager;

import static org.junit.jupiter.api.Assertions.*;

public class ProfileScreenTest {

    private final PasswordHasher hasher =
            new PBKDF2PasswordHasher();

    private User createUser(UserManager manager) {
        return manager.registerUser(
                "Alice Smith",
                "alice@example.com",
                "+61412345678",
                "U001",
                "alice",
                hasher.hash("oldPassword123")
        );
    }

    private List<Component> allComponents(Container container) {
        List<Component> result = new ArrayList<>();

        for (Component component : container.getComponents()) {
            result.add(component);

            if (component instanceof Container) {
                result.addAll(
                        allComponents((Container) component)
                );
            }
        }

        return result;
    }

    private JButton button(ProfileScreen screen, String text) {
        return allComponents(screen.getPanel())
                .stream()
                .filter(component -> component instanceof JButton)
                .map(component -> (JButton) component)
                .filter(candidate -> text.equals(candidate.getText()))
                .findFirst()
                .orElseThrow(() ->
                        new AssertionError("Button not found: " + text));
    }

    private JTextField textField(ProfileScreen screen, int index) {
        List<JTextField> fields = allComponents(screen.getPanel())
                .stream()
                .filter(component ->
                        component instanceof JTextField
                        && !(component instanceof JPasswordField))
                .map(component -> (JTextField) component)
                .toList();

        return fields.get(index);
    }

    private JPasswordField passwordField(
            ProfileScreen screen, int index) {

        List<JPasswordField> fields =
                allComponents(screen.getPanel())
                        .stream()
                        .filter(component ->
                                component instanceof JPasswordField)
                        .map(component ->
                                (JPasswordField) component)
                        .toList();

        return fields.get(index);
    }

    @Test
    void shouldHaveCorrectScreenIdAndPanel() {
        UserManager manager = new UserManager();
        Navigator navigator = new Navigator(new MainFrame());

        ProfileScreen screen = new ProfileScreen(
                navigator,
                manager,
                hasher,
                () -> null
        );

        assertEquals("profile", screen.getId());
        assertNotNull(screen.getPanel());
    }

    @Test
    void shouldDisplayCurrentProfileInformation() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        screen.onShow();

        assertEquals("Alice Smith", textField(screen, 0).getText());
        assertEquals("alice@example.com", textField(screen, 1).getText());
        assertEquals("+61412345678", textField(screen, 2).getText());
    }

    @Test
    void shouldUpdateProfileThroughGui() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        AtomicInteger callbackCount = new AtomicInteger();

        screen.setOnProfileUpdated(updated -> {
            assertSame(user, updated);
            callbackCount.incrementAndGet();
        });

        screen.onShow();

        textField(screen, 0).setText("Alice Johnson");
        textField(screen, 1).setText("johnson@example.com");
        textField(screen, 2).setText("+61498765432");

        button(screen, "Save Profile").doClick();

        assertEquals("Alice Johnson", user.getFullName());
        assertEquals("johnson@example.com", user.getEmail());
        assertEquals("+61498765432", user.getPhone());

        assertEquals("U001", user.getId());
        assertEquals("alice", user.getUsername());

        assertEquals(1, callbackCount.get());
        assertEquals(
                "Profile updated successfully.",
                screen.getStatusMessage()
        );
    }

    @Test
    void shouldRejectInvalidProfileWithoutSaving() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        AtomicInteger callbackCount = new AtomicInteger();
        screen.setOnProfileUpdated(
                updated -> callbackCount.incrementAndGet()
        );

        screen.onShow();

        textField(screen, 0).setText("Changed Name");
        textField(screen, 1).setText("invalid-email");
        textField(screen, 2).setText("+61498765432");

        button(screen, "Save Profile").doClick();

        assertEquals("Alice Smith", user.getFullName());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals("+61412345678", user.getPhone());

        assertEquals(0, callbackCount.get());
        assertTrue(
                screen.getStatusMessage()
                        .startsWith("Failed to update profile:")
        );
    }

    @Test
    void shouldChangePasswordThroughGui() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        AtomicInteger callbackCount = new AtomicInteger();
        screen.setOnProfileUpdated(
                updated -> callbackCount.incrementAndGet()
        );

        screen.onShow();

        passwordField(screen, 0).setText("oldPassword123");
        passwordField(screen, 1).setText("newPassword456");

        button(screen, "Change Password").doClick();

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

        assertEquals(1, callbackCount.get());
        assertEquals(
                "Password changed successfully.",
                screen.getStatusMessage()
        );

        assertEquals(
                0,
                passwordField(screen, 0).getPassword().length
        );

        assertEquals(
                0,
                passwordField(screen, 1).getPassword().length
        );
    }

    @Test
    void shouldRejectIncorrectCurrentPassword() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        String originalHash = user.getPasswordHash();

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        AtomicInteger callbackCount = new AtomicInteger();
        screen.setOnProfileUpdated(
                updated -> callbackCount.incrementAndGet()
        );

        screen.onShow();

        passwordField(screen, 0).setText("wrongPassword");
        passwordField(screen, 1).setText("newPassword456");

        button(screen, "Change Password").doClick();

        assertEquals(originalHash, user.getPasswordHash());
        assertEquals(0, callbackCount.get());

        assertTrue(
                screen.getStatusMessage()
                        .startsWith("Failed to change password:")
        );
    }

    @Test
    void shouldPreventUnauthenticatedProfileUpdates() {
        UserManager manager = new UserManager();

        AtomicReference<User> currentUser =
                new AtomicReference<>(null);

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                currentUser::get
        );

        AtomicInteger callbackCount = new AtomicInteger();
        screen.setOnProfileUpdated(
                updated -> callbackCount.incrementAndGet()
        );

        screen.onShow();

        assertEquals(
                "Please log in first.",
                screen.getStatusMessage()
        );

        button(screen, "Save Profile").doClick();
        button(screen, "Change Password").doClick();

        assertEquals(0, callbackCount.get());
        assertTrue(manager.getUsers().isEmpty());
    }

    @Test
    void shouldHaveAllProfileActionButtons() {
        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                new UserManager(),
                hasher,
                () -> null
        );

        assertNotNull(button(screen, "Save Profile"));
        assertNotNull(button(screen, "Change Password"));
        assertNotNull(button(screen, "Back"));
    }

    // A4 AC5: Reject invalid phone numbers.
    @Test
    void shouldRejectInvalidPhoneWithErrorMessage() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        AtomicInteger callbackCount = new AtomicInteger();
        screen.setOnProfileUpdated(
                updated -> callbackCount.incrementAndGet()
        );

        screen.onShow();

        textField(screen, 0).setText("Changed Name");
        textField(screen, 1).setText("changed@example.com");
        textField(screen, 2).setText("invalid-phone");

        button(screen, "Save Profile").doClick();

        assertEquals("Alice Smith", user.getFullName());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals("+61412345678", user.getPhone());
        assertEquals(0, callbackCount.get());

        String message = screen.getStatusMessage();

        assertTrue(message.startsWith("Failed to update profile:"));
        assertTrue(message.length() > "Failed to update profile:".length());
    }

    // A4 AC5: Reject blank required profile fields.
    @Test
    void shouldRejectBlankProfileFieldsWithErrorMessage() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        AtomicInteger callbackCount = new AtomicInteger();
        screen.setOnProfileUpdated(
                updated -> callbackCount.incrementAndGet()
        );

        screen.onShow();

        textField(screen, 0).setText("");
        textField(screen, 1).setText("changed@example.com");
        textField(screen, 2).setText("+61498765432");

        button(screen, "Save Profile").doClick();

        assertEquals("Alice Smith", user.getFullName());
        assertEquals("alice@example.com", user.getEmail());
        assertEquals("+61412345678", user.getPhone());
        assertEquals(0, callbackCount.get());

        assertTrue(
                screen.getStatusMessage().contains(
                        "All profile fields are required."
                )
        );
    }

    // A4 AC5: Explain why password changes are rejected.
    @Test
    void shouldShowClearErrorForIncorrectCurrentPassword() {
        UserManager manager = new UserManager();
        User user = createUser(manager);

        String originalHash = user.getPasswordHash();

        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                manager,
                hasher,
                () -> user
        );

        AtomicInteger callbackCount = new AtomicInteger();
        screen.setOnProfileUpdated(
                updated -> callbackCount.incrementAndGet()
        );

        screen.onShow();

        passwordField(screen, 0).setText("wrongPassword");
        passwordField(screen, 1).setText("newPassword456");

        button(screen, "Change Password").doClick();

        assertEquals(originalHash, user.getPasswordHash());
        assertEquals(0, callbackCount.get());

        assertTrue(
                screen.getStatusMessage().contains(
                        "Current password is incorrect."
                )
        );
    }
}