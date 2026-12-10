package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;
import vsas.PBKDF2PasswordHasher;
import vsas.Role;
import vsas.User;
import vsas.UserManager;

/** IMP-7: grey hints explaining User ID vs Username. Labels work headless. */
class FieldHintsTest {

    private static <T extends Component> List<T> all(Container parent, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container container) {
                found.addAll(all(container, type));
            }
        }
        return found;
    }

    private static JLabel labelContaining(Container parent, String text) {
        return all(parent, JLabel.class).stream()
                .filter(label -> label.getText().contains(text))
                .findFirst()
                .orElse(null);
    }

    // --- the helper ---

    @Test
    void hintIsASmallerGreyLineUnderTheLabel() {
        JLabel label = FieldHints.labelWithHint("User ID:", FieldHints.USER_ID_HINT);

        assertTrue(label.getText().startsWith("<html>User ID:<br>"));
        assertTrue(label.getText().contains("<font size='-2' color='#808080'>" + FieldHints.USER_ID_HINT + "</font>"));
        assertEquals(FieldHints.USER_ID_HINT, label.getToolTipText());
    }

    @Test
    void hintKeepsTheLabelsFontFamily() {
        JLabel plain = new JLabel("User ID:");
        JLabel hinted = FieldHints.labelWithHint("User ID:", FieldHints.USER_ID_HINT);

        assertEquals(plain.getFont().getFamily(), hinted.getFont().getFamily());
        assertTrue(hinted.getPreferredSize().height > plain.getPreferredSize().height);   // two lines
    }

    @Test
    void specialCharactersAreShownLiterally() {
        JLabel label = FieldHints.labelWithHint("A & B", "<b>not bold</b>");

        assertTrue(label.getText().contains("A &amp; B"));
        assertTrue(label.getText().contains("&lt;b&gt;not bold&lt;/b&gt;"));
    }

    @Test
    void hintTextsAreAsAgreed() {
        assertEquals("Used to log in. Must be unique.", FieldHints.USER_ID_HINT);
        assertEquals("Display name, shown to other users. Doesn't need to be unique.", FieldHints.USERNAME_HINT);
        assertEquals("The ID you registered with (not your username).", FieldHints.LOGIN_USER_ID_HINT);
    }

    // --- on the screens ---

    @Test
    void registerScreenExplainsUserIdAndUsername() {
        RegisterScreen screen = new RegisterScreen(new Navigator(new MainFrame()), new UserManager(), new PBKDF2PasswordHasher());

        assertNotNull(labelContaining(screen.getPanel(), FieldHints.USER_ID_HINT));
        assertNotNull(labelContaining(screen.getPanel(), FieldHints.USERNAME_HINT));
        assertEquals(6, all(screen.getPanel(), JTextField.class).size());   // 5 text + 1 password: no new boxes
    }

    @Test
    void loginScreenExplainsWhichIdToUse() {
        LoginScreen screen = new LoginScreen(new Navigator(new MainFrame()), new UserManager(), new PBKDF2PasswordHasher());

        assertNotNull(labelContaining(screen.getPanel(), FieldHints.LOGIN_USER_ID_HINT));
        assertNotNull(labelContaining(screen.getPanel(), "User ID:"));
    }

    @Test
    void profileScreenShowsReadOnlyIdAndUsernameWithHints() {
        UserManager users = new UserManager();
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");
        ProfileScreen screen = new ProfileScreen(new Navigator(new MainFrame()), users, new PBKDF2PasswordHasher(), () -> alice);

        screen.onShow();

        assertNotNull(labelContaining(screen.getPanel(), FieldHints.USER_ID_HINT));
        assertNotNull(labelContaining(screen.getPanel(), FieldHints.USERNAME_HINT));
        List<String> texts = all(screen.getPanel(), JLabel.class).stream().map(JLabel::getText).toList();
        assertTrue(texts.contains("U1"));
        assertTrue(texts.contains("alice"));
        // still only the 3 editable boxes + 2 password boxes: ID and username can't be edited
        assertEquals(5, all(screen.getPanel(), JTextField.class).size());
    }

    @Test
    void profileScreenClearsIdAndUsernameWhenNobodyIsLoggedIn() {
        ProfileScreen screen = new ProfileScreen(new Navigator(new MainFrame()), new UserManager(),
                new PBKDF2PasswordHasher(), () -> null);

        screen.onShow();

        List<String> texts = all(screen.getPanel(), JLabel.class).stream().map(JLabel::getText).toList();
        assertFalse(texts.contains("U1"));
        assertEquals("Please log in first.", screen.getStatusMessage());
    }

    @Test
    void profileScreenTreatsAdminAsNotEditable() {
        User admin = new User("Administrator", "", "", "admin", "admin", "h", Role.ADMIN);
        ProfileScreen screen = new ProfileScreen(new Navigator(new MainFrame()), new UserManager(),
                new PBKDF2PasswordHasher(), () -> admin);

        screen.onShow();

        assertFalse(all(screen.getPanel(), JLabel.class).stream().map(JLabel::getText).toList().contains("admin"));
    }
}
