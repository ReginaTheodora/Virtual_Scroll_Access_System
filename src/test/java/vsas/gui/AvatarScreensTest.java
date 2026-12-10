package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vsas.Avatar;
import vsas.PasswordHasher;
import vsas.User;
import vsas.UserManager;

/** IMP-6: choosing an avatar on Register and My Profile, and seeing it in the header. Headless. */
class AvatarScreensTest {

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
    private List<User> saved;

    @BeforeEach
    void setUp() {
        users = new UserManager();
        saved = new ArrayList<>();
    }

    private static List<JTextField> textBoxes(Container parent) {
        List<JTextField> found = new ArrayList<>();
        for (Component child : parent.getComponents()) {
            if (child instanceof JTextField field && !(child instanceof JPasswordField)) {
                found.add(field);
            }
            if (child instanceof Container container) {
                found.addAll(textBoxes(container));
            }
        }
        return found;
    }

    private static JButton button(Container parent, String text) {
        return TestComponents.button(parent, text);   // searches nested panels (IMP-14 form layout)
    }

    /** Every component on the screen, in the order they were added (including nested panels). */
    private static List<Component> allInOrder(Container parent) {
        List<Component> found = new ArrayList<>();
        for (Component child : parent.getComponents()) {
            found.add(child);
            if (child instanceof Container container) {
                found.addAll(allInOrder(container));
            }
        }
        return found;
    }

    private RegisterScreen registerAlice(Avatar choice) {
        RegisterScreen screen = new RegisterScreen(new Navigator(new MainFrame()), users, HASHER);
        screen.setOnRegistrationSuccess(user -> saved.add(user));
        List<JTextField> boxes = textBoxes(screen.getPanel());
        boxes.get(0).setText("Alice Smith");
        boxes.get(1).setText("alice@email.com");
        boxes.get(2).setText("+61412345678");
        boxes.get(3).setText("U1");
        boxes.get(4).setText("alice");
        for (Component c : allInOrder(screen.getPanel())) {
            if (c instanceof JPasswordField password) {
                password.setText("password123");
            }
        }
        if (choice != null) {
            screen.chooseAvatar(choice);
        }
        button(screen.getPanel(), "Register").doClick();
        return screen;
    }

    // --- Register ---

    @Test
    void chosenAvatarIsKeptAndSetBeforeSaving() {
        registerAlice(Avatar.GREEN_SQUARE);

        assertEquals(Avatar.GREEN_SQUARE, users.findById("U1").orElseThrow().getAvatar());
        assertEquals(Avatar.GREEN_SQUARE, saved.get(0).getAvatar());   // already set when the save callback ran
    }

    @Test
    void noChoiceMeansDefault() {
        registerAlice(null);

        assertEquals(Avatar.DEFAULT, users.findById("U1").orElseThrow().getAvatar());
    }

    @Test
    void chooserResetsAfterSuccessfulRegistration() {
        RegisterScreen screen = registerAlice(Avatar.PURPLE_DIAMOND);

        assertEquals(Avatar.DEFAULT, screen.getChosenAvatar());
    }

    @Test
    void avatarRowSitsAboveTheButtons() {
        RegisterScreen screen = new RegisterScreen(new Navigator(new MainFrame()), users, HASHER);
        List<Component> parts = allInOrder(screen.getPanel());

        int avatarLabel = -1;
        int registerButton = -1;
        for (int i = 0; i < parts.size(); i++) {
            if (parts.get(i) instanceof JLabel label && "Avatar:".equals(label.getText())) {
                avatarLabel = i;
            }
            if (parts.get(i) instanceof JButton b && "Register".equals(b.getText())) {
                registerButton = i;
            }
        }

        assertTrue(avatarLabel >= 0, "Avatar row is missing");
        assertTrue(avatarLabel < registerButton, "Avatar row should come before the Register button");
    }

    // --- My Profile ---

    private ProfileScreen profileFor(User user) {
        ProfileScreen screen = new ProfileScreen(new Navigator(new MainFrame()), users, HASHER, () -> user);
        screen.setOnProfileUpdated(saved::add);
        screen.onShow();
        return screen;
    }

    @Test
    void profileShowsTheCurrentAvatar() {
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");
        users.updateAvatar(alice, Avatar.ORANGE_TRIANGLE);

        assertEquals(Avatar.ORANGE_TRIANGLE, profileFor(alice).getChosenAvatar());
    }

    @Test
    void saveProfileChangesTheAvatar() {
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");
        ProfileScreen screen = profileFor(alice);

        screen.chooseAvatar(Avatar.BLUE_CIRCLE);
        button(screen.getPanel(), "Save Profile").doClick();

        assertEquals("Profile updated successfully.", screen.getStatusMessage());
        assertEquals(Avatar.BLUE_CIRCLE, alice.getAvatar());
        assertEquals(1, saved.size());
    }

    @Test
    void invalidProfileKeepsTheOldAvatar() {
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");
        ProfileScreen screen = profileFor(alice);

        screen.chooseAvatar(Avatar.BLUE_CIRCLE);
        textBoxes(screen.getPanel()).get(0).setText("Alice2");
        button(screen.getPanel(), "Save Profile").doClick();

        assertEquals(Avatar.DEFAULT, alice.getAvatar());
        assertEquals(0, saved.size());
    }

    @Test
    void profileShowsDefaultWhenNobodyIsLoggedIn() {
        assertEquals(Avatar.DEFAULT, profileFor(null).getChosenAvatar());
    }

    // --- Header ---

    @Test
    void headerShowsTheAvatarIcon() {
        MainFrame frame = new MainFrame();

        frame.setCurrentUser("alice", "User", Avatar.GREEN_SQUARE);

        assertEquals(Avatar.GREEN_SQUARE, frame.getHeaderAvatar());
        assertEquals("Welcome, alice!  |  User Type: User", frame.getHeaderText());
    }

    @Test
    void headerUsesDefaultWhenNoAvatarIsGiven() {
        MainFrame frame = new MainFrame();

        frame.setCurrentUser("admin", "Admin");
        assertEquals(Avatar.DEFAULT, frame.getHeaderAvatar());

        frame.setCurrentUser("alice", "User", null);
        assertEquals(Avatar.DEFAULT, frame.getHeaderAvatar());
    }

    @Test
    void logoutRemovesTheHeaderAvatar() {
        MainFrame frame = new MainFrame();
        frame.setCurrentUser("alice", "User", Avatar.BLUE_CIRCLE);

        frame.clearCurrentUser();

        assertNull(frame.getHeaderAvatar());
        assertEquals(MainFrame.NOT_LOGGED_IN, frame.getHeaderText());
    }
}
