package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vsas.LoginMessages;
import vsas.PasswordHasher;
import vsas.UserManager;

/** IMP-5: clear, specific login messages. Headless. */
class LoginScreenMessagesTest {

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

    private LoginScreen screen;
    private JTextField userId;
    private JPasswordField password;
    private JButton login;
    private JButton continueButton;

    @BeforeEach
    void setUp() {
        UserManager users = new UserManager();
        users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", HASHER.hash("secret"));
        screen = new LoginScreen(new Navigator(new MainFrame()), users, HASHER);

        for (Component c : screen.getPanel().getComponents()) {
            if (c instanceof JPasswordField p) {
                password = p;
            } else if (c instanceof JTextField t) {
                userId = t;
            } else if (c instanceof JButton b && b.getText().equals("Login")) {
                login = b;
            } else if (c instanceof JButton b && b.getText().startsWith("Continue")) {
                continueButton = b;
            }
        }
    }

    private void tryLogin(String id, String pass) {
        userId.setText(id);
        password.setText(pass);
        login.doClick();
    }

    @Test
    void blankFieldsGetSpecificMessages() {
        tryLogin("", "");
        assertEquals(LoginMessages.MISSING_BOTH, screen.getStatusMessage());

        tryLogin("", "secret");
        assertEquals(LoginMessages.MISSING_USER_ID, screen.getStatusMessage());

        tryLogin("U1", "");
        assertEquals(LoginMessages.MISSING_PASSWORD, screen.getStatusMessage());

        assertNull(screen.getLoggedInUser());
        assertFalse(continueButton.isEnabled());
    }

    @Test
    void wrongIdAndWrongPasswordLookTheSame() {
        tryLogin("NOBODY", "secret");
        String unknownId = screen.getStatusMessage();

        tryLogin("U1", "wrong");
        String wrongPassword = screen.getStatusMessage();

        assertEquals(LoginMessages.INVALID_CREDENTIALS, unknownId);
        assertEquals(unknownId, wrongPassword);
        assertNull(screen.getLoggedInUser());
    }

    @Test
    void passwordBoxIsClearedEvenWhenAFieldIsMissing() {
        tryLogin("", "secret");

        assertEquals(0, password.getPassword().length);
    }

    @Test
    void successStillWelcomesTheUser() {
        tryLogin("U1", "secret");

        assertEquals("Welcome, alice!", screen.getStatusMessage());
        assertTrue(continueButton.isEnabled());
    }

    @Test
    void messageIsClearedWhenTheScreenIsShownAgain() {
        tryLogin("U1", "wrong");
        assertEquals(LoginMessages.INVALID_CREDENTIALS, screen.getStatusMessage());

        screen.onShow();

        assertEquals("", screen.getStatusMessage());
        assertEquals("", userId.getText());
    }

    @Test
    void failedAttemptAfterSuccessLogsOutTheOldAttempt() {
        tryLogin("U1", "secret");
        tryLogin("", "");

        assertNull(screen.getLoggedInUser());
        assertFalse(continueButton.isEnabled());
    }
}
