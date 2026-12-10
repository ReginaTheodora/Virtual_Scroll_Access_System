
package vsas.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import org.junit.jupiter.api.Test;

import vsas.UserManager;
import vsas.PasswordHasher;
import vsas.PBKDF2PasswordHasher;
import vsas.ScrollManager;

public class LoginScreenTest {

    // =========================
    // E2: GUI Navigation
    // =========================

    @Test
    void loginScreenShouldHaveCorrectId() {
        Navigator navigator = new Navigator(new MainFrame());
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        LoginScreen screen = new LoginScreen(
                navigator, manager, hasher
        );

        assertEquals("login", screen.getId());
        assertNotNull(screen.getPanel());
    }

    @Test
    void backButtonShouldReturnToWelcomeScreen() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        LoginScreen screen = new LoginScreen(
                navigator,
                new UserManager(),
                new PBKDF2PasswordHasher()
        );

        navigator.registerScreen(
                new WelcomeScreen(navigator, () -> {})
        );
        navigator.registerScreen(screen);

        navigator.showScreen(LoginScreen.ID);

        JButton backButton = null;

        for (Component component : screen.getPanel().getComponents()) {
            if (component instanceof JButton
                    && ((JButton) component).getText().equals("Back")) {
                backButton = (JButton) component;
            }
        }

        assertNotNull(backButton);
        backButton.doClick();

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    // =========================
    // A2: User Login
    // =========================

    @Test
    void correctPasswordShouldLogin() {
        Navigator navigator = new Navigator(new MainFrame());
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        manager.registerUser(
                "Adeline",
                "adel@email.com",
                "+61412345678",
                "U001",
                "adeline",
                hasher.hash("password123")
        );

        LoginScreen screen = new LoginScreen(
                navigator, manager, hasher
        );

        JTextField userId = null;
        JPasswordField password = null;
        JButton loginButton = null;

        for (Component component : screen.getPanel().getComponents()) {
            if (component instanceof JPasswordField) {
                password = (JPasswordField) component;
            } else if (component instanceof JTextField) {
                userId = (JTextField) component;
            } else if (component instanceof JButton
                    && ((JButton) component).getText().equals("Login")) {
                loginButton = (JButton) component;
            }
        }

        assertNotNull(userId);
        assertNotNull(password);
        assertNotNull(loginButton);

        userId.setText("U001");
        password.setText("password123");
        loginButton.doClick();

        assertNotNull(screen.getLoggedInUser());
        assertEquals(
                "U001",
                screen.getLoggedInUser().getId()
        );

        assertEquals(
                "adeline",
                screen.getLoggedInUser().getUsername()
        );
    }

    @Test
    void wrongPasswordShouldBeRejected() {
        Navigator navigator = new Navigator(new MainFrame());
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        manager.registerUser(
                "Adeline",
                "adel@email.com",
                "+61412345678",
                "U001",
                "adeline",
                hasher.hash("password123")
        );

        LoginScreen screen = new LoginScreen(
                navigator, manager, hasher
        );

        JTextField userId = null;
        JPasswordField password = null;
        JButton loginButton = null;

        for (Component component : screen.getPanel().getComponents()) {
            if (component instanceof JPasswordField) {
                password = (JPasswordField) component;
            } else if (component instanceof JTextField) {
                userId = (JTextField) component;
            } else if (component instanceof JButton
                    && ((JButton) component).getText().equals("Login")) {
                loginButton = (JButton) component;
            }
        }

        assertNotNull(userId);
        assertNotNull(password);
        assertNotNull(loginButton);

        userId.setText("U001");
        password.setText("wrongpassword");
        loginButton.doClick();

        assertNull(screen.getLoggedInUser());

        assertEquals(
                "Invalid user ID or password.",
                screen.getStatusMessage()
        );
    }

    @Test
    void loginSuccessShouldTriggerCallback() {
        Navigator navigator = new Navigator(new MainFrame());
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        manager.registerUser(
                "Peter Parker",
                "peter@example.com",
                "+61412345678",
                "U001",
                "peter",
                hasher.hash("password123")
        );

        LoginScreen screen = new LoginScreen(
                navigator, manager, hasher
        );

        final boolean[] callbackCalled = {false};

        screen.setOnLoginSuccess(user -> {
            callbackCalled[0] = true;
            assertEquals("peter", user.getUsername());
        });

        JTextField userId = null;
        JPasswordField password = null;
        JButton loginButton = null;

        for (Component component : screen.getPanel().getComponents()) {
            if (component instanceof JPasswordField) {
                password = (JPasswordField) component;
            } else if (component instanceof JTextField) {
                userId = (JTextField) component;
            } else if (component instanceof JButton
                    && ((JButton) component).getText().equals("Login")) {
                loginButton = (JButton) component;
            }
        }

        assertNotNull(userId);
        assertNotNull(password);
        assertNotNull(loginButton);

        userId.setText("U001");
        password.setText("password123");
        loginButton.doClick();

        assertTrue(callbackCalled[0]);
    }

    // =========================
    // E2: Login and Scroll Navigation
    // =========================

    @Test
    void continueButtonShouldOpenViewScrollsAfterLogin() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        manager.registerUser(
                "Adeline",
                "adel@email.com",
                "+61412345678",
                "U001",
                "adeline",
                hasher.hash("password123")
        );

        LoginScreen loginScreen =
                new LoginScreen(navigator, manager, hasher);

        ViewScrollsScreen viewScreen =
                new ViewScrollsScreen(
                        navigator,
                        new ScrollManager()
                );

        navigator.registerScreen(loginScreen);
        navigator.registerScreen(viewScreen);

        navigator.showScreen(LoginScreen.ID);

        JTextField userId = null;
        JPasswordField password = null;
        JButton loginButton = null;
        JButton continueButton = null;

        for (Component component : loginScreen.getPanel().getComponents()) {
            if (component instanceof JPasswordField) {
                password = (JPasswordField) component;
            } else if (component instanceof JTextField) {
                userId = (JTextField) component;
            } else if (component instanceof JButton) {
                JButton button = (JButton) component;

                if (button.getText().equals("Login")) {
                    loginButton = button;
                } else if (button.getText().equals("Continue to Scrolls")) {
                    continueButton = button;
                }
            }
        }

        assertNotNull(userId);
        assertNotNull(password);
        assertNotNull(loginButton);
        assertNotNull(continueButton);

        assertFalse(continueButton.isEnabled());

        userId.setText("U001");
        password.setText("password123");
        loginButton.doClick();

        assertTrue(continueButton.isEnabled());

        continueButton.doClick();

        assertEquals(
                ViewScrollsScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void returningToLoginScreenShouldPreserveLoggedInUser() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        manager.registerUser(
                "Alex Morgan",
                "alex@example.com",
                "+61412345678",
                "U001",
                "alex",
                hasher.hash("password123")
        );

        LoginScreen screen = new LoginScreen(
                navigator, manager, hasher
        );

        navigator.registerScreen(screen);
        navigator.showScreen(LoginScreen.ID);

        JTextField userId = null;
        JPasswordField password = null;
        JButton loginButton = null;
        JButton continueButton = null;

        for (Component component : screen.getPanel().getComponents()) {
            if (component instanceof JPasswordField) {
                password = (JPasswordField) component;
            } else if (component instanceof JTextField) {
                userId = (JTextField) component;
            } else if (component instanceof JButton) {
                JButton button = (JButton) component;

                if (button.getText().equals("Login")) {
                    loginButton = button;
                } else if (button.getText().equals("Continue to Scrolls")) {
                    continueButton = button;
                }
            }
        }

        assertNotNull(userId);
        assertNotNull(password);
        assertNotNull(loginButton);
        assertNotNull(continueButton);

        userId.setText("U001");
        password.setText("password123");
        loginButton.doClick();

        assertNotNull(screen.getLoggedInUser());

        screen.onShow();

        assertNotNull(screen.getLoggedInUser());
        assertTrue(continueButton.isEnabled());
    }

    @Test
    void continueWithoutLoginShouldNotNavigate() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        LoginScreen screen = new LoginScreen(
                navigator,
                new UserManager(),
                new PBKDF2PasswordHasher()
        );

        navigator.registerScreen(screen);
        navigator.showScreen(LoginScreen.ID);

        JButton continueButton = null;

        for (Component component : screen.getPanel().getComponents()) {
            if (component instanceof JButton
                    && ((JButton) component).getText()
                            .equals("Continue to Scrolls")) {
                continueButton = (JButton) component;
            }
        }

        assertNotNull(continueButton);
        assertFalse(continueButton.isEnabled());

        for (java.awt.event.ActionListener listener :
                continueButton.getActionListeners()) {
            listener.actionPerformed(
                    new java.awt.event.ActionEvent(
                            continueButton,
                            java.awt.event.ActionEvent.ACTION_PERFORMED,
                            "Continue to Scrolls"
                    )
            );
        }

        assertEquals(
                LoginScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    // =========================
    // A5: Display User Name and Type
    // =========================

    @Test
    void successfulLoginUpdatesHeader() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        manager.registerUser(
                "Chris Evans",
                "chris@example.com",
                "+61412345678",
                "U001",
                "chris",
                hasher.hash("password123")
        );

        LoginScreen screen = new LoginScreen(
                navigator, manager, hasher
        );

        screen.setOnLoginSuccess(user ->
                frame.setCurrentUser(
                        user.getFullName(),
                        user.getRole().getDisplayName()
                )
        );

        JTextField userId = null;
        JPasswordField password = null;
        JButton loginButton = null;

        for (Component component : screen.getPanel().getComponents()) {
            if (component instanceof JPasswordField) {
                password = (JPasswordField) component;
            } else if (component instanceof JTextField) {
                userId = (JTextField) component;
            } else if (component instanceof JButton
                    && ((JButton) component).getText().equals("Login")) {
                loginButton = (JButton) component;
            }
        }

        assertNotNull(userId);
        assertNotNull(password);
        assertNotNull(loginButton);

        userId.setText("U001");
        password.setText("password123");
        loginButton.doClick();

        assertEquals(
                "Welcome, Chris Evans!  |  User Type: User",
                frame.getHeaderText()
        );
    }

    @Test
    void duplicateUsernamesShouldLoginUsingCorrectUserId() {
        Navigator navigator = new Navigator(new MainFrame());
        UserManager manager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        // Two accounts share the same username
        manager.registerUser(
                "Adeline",
                "adeline@example.com",
                "+61412345678",
                "U001",
                "sameusername",
                hasher.hash("password123")
        );

        manager.registerUser(
                "Regina",
                "regina@example.com",
                "+61487654321",
                "U002",
                "sameusername",
                hasher.hash("password123")
        );

        LoginScreen screen = new LoginScreen(
                navigator, manager, hasher
        );

        // Find Login fields and button
        JTextField userIdField =
                (JTextField) screen.getPanel().getComponent(1);

        JPasswordField passwordField =
                (JPasswordField) screen.getPanel().getComponent(3);

        JButton loginButton =
                (JButton) screen.getPanel().getComponent(4);

        // Login using User B's unique ID
        userIdField.setText("U002");
        passwordField.setText("password123");
        loginButton.doClick();

        assertNotNull(screen.getLoggedInUser());

        // Must authenticate U002, not U001
        assertEquals(
                "U002",
                screen.getLoggedInUser().getId()
        );

        assertEquals(
                "Regina",
                screen.getLoggedInUser().getFullName()
        );
    }
}
