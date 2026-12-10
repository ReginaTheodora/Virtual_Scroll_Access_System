
package vsas.gui;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vsas.ContactValidator;
import vsas.PasswordHasher;
import vsas.User;
import vsas.UserManager;

/** IMP-7: full names are checked on Register and My Profile. Runs headless. */
class FullNameValidationScreensTest {

    /** Fast stand-in for the real hasher; these tests are about names, not passwords. */
    private static final PasswordHasher HASHER = new PasswordHasher() {
        @Override
        public String hash(String raw) {
            return "hashed:" + raw;
        }

        @Override
        public boolean matches(String raw, String hash) {
            return hash.equals(hash(raw));
        }
    };

    private UserManager users;

    @BeforeEach
    void setUp() {
        users = new UserManager();
    }

    private static List<JTextField> textBoxes(Container parent) {
        List<JTextField> found = new ArrayList<>();

        for (Component child : parent.getComponents()) {
            if (child instanceof JTextField field
                    && !(child instanceof JPasswordField)) {
                found.add(field);
            }

            if (child instanceof Container container) {
                found.addAll(textBoxes(container));
            }
        }

        return found;
    }

    private static JPasswordField passwordBox(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JPasswordField password) {
                return password;
            }

            if (child instanceof Container container) {
                JPasswordField found = findPasswordBox(container);
                if (found != null) {
                    return found;
                }
            }
        }

        throw new AssertionError("Password field not found");
    }

    private static JPasswordField findPasswordBox(Container parent) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JPasswordField password) {
                return password;
            }

            if (child instanceof Container container) {
                JPasswordField found = findPasswordBox(container);
                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    private static JButton button(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton b && text.equals(b.getText())) {
                return b;
            }

            if (child instanceof Container container) {
                JButton found = button(container, text);
                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    // --- Register ---

    private RegisterScreen register(String fullName) {
        RegisterScreen screen = new RegisterScreen(
                new Navigator(new MainFrame()),
                users,
                HASHER
        );

        List<JTextField> boxes = textBoxes(screen.getPanel());

        boxes.get(0).setText(fullName);
        boxes.get(1).setText("alice@email.com");
        boxes.get(2).setText("+61412345678");
        boxes.get(3).setText("U1");
        boxes.get(4).setText("alice");

        passwordBox(screen.getPanel()).setText("password123");

        button(screen.getPanel(), "Register").doClick();

        return screen;
    }

    @Test
    void registerRejectsInvalidCharacters() {
        RegisterScreen screen = register("Alice2");

        assertTrue(screen.getStatusMessage()
                .contains(ContactValidator.FULL_NAME_CHARACTERS_MESSAGE));

        assertTrue(users.getUsers().isEmpty());
    }

    @Test
    void registerRejectsSingleLetterName() {
        RegisterScreen screen = register("A");

        assertTrue(screen.getStatusMessage()
                .contains(ContactValidator.FULL_NAME_TOO_SHORT));

        assertTrue(users.getUsers().isEmpty());
    }

    @Test
    void registerSavesTheTidiedName() {
        RegisterScreen screen = register("   Mary-Jane    O'Neil ");

        assertEquals(
                "Registration successful.",
                screen.getStatusMessage()
        );

        assertEquals(
                "Mary-Jane O'Neil",
                users.findById("U1").orElseThrow().getFullName()
        );
    }

    @Test
    void registerWithBlankNameShowsRequiredMessage() {
        RegisterScreen screen = register("  ");

        assertTrue(screen.getStatusMessage()
                .contains(ContactValidator.FULL_NAME_REQUIRED));

        assertTrue(users.getUsers().isEmpty());
    }

    // --- My Profile ---

    private ProfileScreen profileFor(User user) {
        ProfileScreen screen = new ProfileScreen(
                new Navigator(new MainFrame()),
                users,
                HASHER,
                () -> user
        );

        screen.onShow();
        return screen;
    }

    private static void saveName(ProfileScreen screen, String fullName) {
        textBoxes(screen.getPanel()).get(0).setText(fullName);
        button(screen.getPanel(), "Save Profile").doClick();
    }

    @Test
    void profileRejectsInvalidNameAndKeepsTheOldOne() {
        User alice = users.registerUser(
                "Alice Smith",
                "alice@email.com",
                "+61412345678",
                "U1",
                "alice",
                "h"
        );

        ProfileScreen screen = profileFor(alice);

        saveName(screen, "Alice@Smith");

        assertEquals(
                "Failed to update profile: "
                        + ContactValidator.FULL_NAME_CHARACTERS_MESSAGE,
                screen.getStatusMessage()
        );

        assertEquals("Alice Smith", alice.getFullName());
    }

    @Test
    void profileRejectsTooLongName() {
        User alice = users.registerUser(
                "Alice Smith",
                "alice@email.com",
                "+61412345678",
                "U1",
                "alice",
                "h"
        );

        ProfileScreen screen = profileFor(alice);

        saveName(screen, "A".repeat(51));

        assertEquals(
                "Failed to update profile: "
                        + ContactValidator.FULL_NAME_TOO_LONG,
                screen.getStatusMessage()
        );

        assertEquals("Alice Smith", alice.getFullName());
    }

    @Test
    void profileSavesTheTidiedName() {
        User alice = users.registerUser(
                "Alice Smith",
                "alice@email.com",
                "+61412345678",
                "U1",
                "alice",
                "h"
        );

        ProfileScreen screen = profileFor(alice);

        saveName(screen, "  José   Smith ");

        assertEquals(
                "Profile updated successfully.",
                screen.getStatusMessage()
        );

        assertEquals("José Smith", alice.getFullName());
    }
}