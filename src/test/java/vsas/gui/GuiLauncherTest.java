
package vsas.gui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vsas.DataStorage;
import vsas.DefaultAdminInitializer;
import vsas.PBKDF2PasswordHasher;
import vsas.PasswordHasher;
import vsas.Scroll;
import vsas.User;
import vsas.UserManager;

class GuiLauncherTest {

    @TempDir
    Path tempDir;

    // =========================
    // Test Setup and Cleanup
    // =========================

    @AfterEach
    void closeWindows() {
        for (Frame frame : Frame.getFrames()) {
            frame.dispose();
        }
    }

    // =========================
    // E2: GUI Setup and Navigation
    // =========================

    @Test
    void setUpCreatesNavigatorAndShowsWelcomeScreen() {
        MainFrame mainFrame = new MainFrame();

        Navigator navigator = GuiLauncher.setUp(
                mainFrame, tempDir
        );

        assertNotNull(navigator);

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    // =========================
    // E3: Data Persistence
    // =========================

    @Test
    void setUpLoadsSavedUsers() throws Exception {
        Path usersFile = tempDir.resolve("users.txt");

        // Existing saved data is loaded without re-registration.
        User testUser = new User(
                "Alex Morgan",
                "alex@example.com",
                "0400000000",
                "U101",
                "alex",
                "testPasswordHash"
        );

        DataStorage.saveUsers(
                List.of(testUser),
                usersFile
        );

        MainFrame mainFrame = new MainFrame();

        Navigator navigator = GuiLauncher.setUp(
                mainFrame, tempDir
        );

        assertNotNull(navigator);

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void setUpThrowsExceptionForInvalidUserData() throws Exception {
        Path usersFile = tempDir.resolve("users.txt");

        Files.writeString(
                usersFile,
                "invalid user data"
        );

        MainFrame mainFrame = new MainFrame();

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> GuiLauncher.setUp(mainFrame, tempDir)
        );

        assertEquals(
                "Failed to load saved application data.",
                exception.getMessage()
        );
    }

    @Test
    void setUpLoadsSavedScrolls() throws Exception {
        Path scrollsFile = tempDir.resolve("scrolls.txt");

        Scroll testScroll = new Scroll(
                "S101",
                "Test Scroll",
                "U101",
                LocalDate.of(2026, 10, 15),
                tempDir.resolve("test-scroll.pdf")
        );

        DataStorage.saveScrolls(
                List.of(testScroll),
                scrollsFile
        );

        MainFrame mainFrame = new MainFrame();

        Navigator navigator = GuiLauncher.setUp(
                mainFrame, tempDir
        );

        assertNotNull(navigator);

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void setUpThrowsExceptionForInvalidScrollData() throws Exception {
        Path scrollsFile = tempDir.resolve("scrolls.txt");

        Files.writeString(
                scrollsFile,
                "invalid scroll data"
        );

        MainFrame mainFrame = new MainFrame();

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> GuiLauncher.setUp(mainFrame, tempDir)
        );

        assertEquals(
                "Failed to load saved application data.",
                exception.getMessage()
        );
    }

    // =========================
    // E2: GUI Startup
    // =========================

    @Test
    void startApplicationOpensGui() {
        assumeFalse(GraphicsEnvironment.isHeadless());

        GuiLauncher.startApplication();
    }

    @Test
    void launchSchedulesGuiStartup() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());

        GuiLauncher.launch();

        SwingUtilities.invokeAndWait(() -> {});
    }

    @Test
    void mainStartsApplication() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());

        GuiLauncher.main(new String[0]);

        SwingUtilities.invokeAndWait(() -> {});
    }

    // =========================
    // A1: Registration and Persistence
    // =========================

    @Test
    void setUpRegistersRegistrationScreen() {
        TestMainFrame mainFrame = new TestMainFrame();

        GuiLauncher.setUp(mainFrame, tempDir);

        Screen screen = mainFrame.screens.get(
                RegisterScreen.ID
        );

        assertNotNull(screen);
    }

    @Test
    void registrationShouldSaveUserToFile() throws Exception {
        TestMainFrame mainFrame = new TestMainFrame();

        GuiLauncher.setUp(mainFrame, tempDir);

        RegisterScreen registerScreen =
                (RegisterScreen) mainFrame.screens.get(
                        RegisterScreen.ID
                );

        assertNotNull(registerScreen);

        List<JTextField> fields =
                findTextFields(registerScreen.getPanel());

        assertEquals(5, fields.size());

        fields.get(0).setText("Alex Morgan");
        fields.get(1).setText("alex@example.com");

        // IMP2: Valid international phone number.
        fields.get(2).setText("+61412345678");

        fields.get(3).setText("U101");
        fields.get(4).setText("alex");

        JPasswordField passwordField =
                findComponent(registerScreen.getPanel(),
                        JPasswordField.class);

        assertNotNull(passwordField);
        passwordField.setText("Password123!");

        JButton registerButton =
                findButton(registerScreen.getPanel(), "Register");

        assertNotNull(registerButton);
        registerButton.doClick();

        Path usersFile = tempDir.resolve("users.txt");

        List<User> savedUsers =
                DataStorage.loadUsers(usersFile);

        // B5: the default admin is saved too, so find the registered user
        assertEquals(2, savedUsers.size());

        User alex = savedUsers.stream()
                .filter(user -> !user.getRole().isAdmin())
                .findFirst()
                .orElseThrow();

        assertEquals(
                "Alex Morgan",
                alex.getFullName()
        );

        assertEquals(
                "alex",
                alex.getUsername()
        );
    }

    // =========================
    // B5: Default Admin at Startup
    // =========================

    @Test
    void firstStartupCreatesAndSavesDefaultAdmin() throws Exception {
        UserManager userManager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        GuiLauncher.setUp(new MainFrame(), userManager, hasher, tempDir);

        assertTrue(userManager.hasAdmin());

        List<User> saved = DataStorage.loadUsers(tempDir.resolve("users.txt"));
        assertEquals(1, saved.size());
        assertTrue(saved.get(0).getRole().isAdmin());
        assertEquals(DefaultAdminInitializer.ADMIN_ID, saved.get(0).getId());

        // Password is stored hashed, never as plain text
        assertFalse(saved.get(0).getPasswordHash().equals(DefaultAdminInitializer.ADMIN_PASSWORD));
        assertTrue(hasher.matches(DefaultAdminInitializer.ADMIN_PASSWORD, saved.get(0).getPasswordHash()));
    }

    @Test
    void restartDoesNotCreateSecondAdmin() throws Exception {
        PasswordHasher hasher = new PBKDF2PasswordHasher();
        GuiLauncher.setUp(new MainFrame(), new UserManager(), hasher, tempDir);
        String savedAfterFirstRun = Files.readString(tempDir.resolve("users.txt"));

        UserManager afterRestart = new UserManager();
        GuiLauncher.setUp(new MainFrame(), afterRestart, hasher, tempDir);

        long admins = afterRestart.getUsers().stream()
                .filter(user -> user.getRole().isAdmin())
                .count();
        assertEquals(1, admins);
        assertEquals(1, afterRestart.getUsers().size());
        assertEquals(savedAfterFirstRun, Files.readString(tempDir.resolve("users.txt")));
    }

    @Test
    void setUpRegistersAdminPanel() {
        Navigator navigator = GuiLauncher.setUp(
                new MainFrame(), new UserManager(), new PBKDF2PasswordHasher(), tempDir);

        assertTrue(navigator.hasScreen(AdminScreen.ID));
    }

    @Test
    void defaultAdminCanLogInWithAdminAndAdmin() {
        UserManager userManager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        GuiLauncher.setUp(new MainFrame(), userManager, hasher, tempDir);

        User admin = userManager.loginUser("admin", "admin", hasher).orElseThrow();
        assertTrue(admin.getRole().isAdmin());
    }

    // =========================
    // A2 / A5: Login and Header
    // =========================

    @Test
    void successfulLoginUpdatesHeaderThroughLauncher() {
        assumeFalse(GraphicsEnvironment.isHeadless());

        MainFrame frame = new MainFrame();
        UserManager userManager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        // IMP2: Valid international phone number.
        userManager.registerUser(
                "Martin Edwards",
                "martin@example.com",
                "+61412345678",
                "U001",
                "martin",
                hasher.hash("password123")
        );

        Navigator navigator = GuiLauncher.setUp(
                frame,
                userManager,
                hasher,
                tempDir
        );

        assertEquals(
                MainFrame.NOT_LOGGED_IN,
                frame.getHeaderText()
        );

        navigator.showScreen(LoginScreen.ID);

        Container root = (Container) ((javax.swing.JPanel)
                frame.getWindow()
                        .getContentPane()
                        .getComponent(1))
                .getComponent(2);

        JTextField userIdField = null;
        JPasswordField passwordField = null;
        JButton loginButton = null;

        java.util.List<Component> pending =
                new java.util.ArrayList<>();

        pending.add(root);

        while (!pending.isEmpty()) {
            Component component =
                    pending.remove(pending.size() - 1);

            if (component instanceof JPasswordField) {
                passwordField = (JPasswordField) component;

            } else if (component instanceof JTextField) {
                userIdField = (JTextField) component;

            } else if (component instanceof JButton
                    && "Login".equals(
                            ((JButton) component).getText()
                    )) {
                loginButton = (JButton) component;
            }

            if (component instanceof Container) {
                for (Component child :
                        ((Container) component).getComponents()) {
                    pending.add(child);
                }
            }
        }

        assertNotNull(userIdField);
        assertNotNull(passwordField);
        assertNotNull(loginButton);

        // IMP3: Authenticate using unique User ID
        userIdField.setText("U001");
        passwordField.setText("password123");
        loginButton.doClick();

        assertEquals(
                // IMP-7: the header shows the username, not the full name
                "Welcome, martin!  |  User Type: User",
                frame.getHeaderText()
        );
    }

    // =========================
    // A7: Logout Integration
    // =========================

    @Test
    void logoutShouldClearUserAndReturnToWelcomeScreen() {
        TestMainFrame frame = new TestMainFrame();
        UserManager userManager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();

        // Create a registered user
        userManager.registerUser(
                "Chris Kwon",
                "chris123@example.com",
                "+61412345678",
                "U001",
                "chriskwon",
                hasher.hash("chriskwon")
        );

        Navigator navigator = GuiLauncher.setUp(
                frame,
                userManager,
                hasher,
                tempDir
        );

        LoginScreen loginScreen =
                (LoginScreen) frame.screens.get(LoginScreen.ID);

        ViewScrollsScreen scrollScreen =
                (ViewScrollsScreen) frame.screens.get(
                        ViewScrollsScreen.ID
                );

        navigator.showScreen(LoginScreen.ID);

        JTextField userIdField =
                (JTextField) loginScreen.getPanel().getComponent(1);

        JPasswordField passwordField =
                (JPasswordField) loginScreen.getPanel().getComponent(3);

        JButton loginButton =
                (JButton) loginScreen.getPanel().getComponent(4);

        userIdField.setText("U001");
        passwordField.setText("chriskwon");
        loginButton.doClick();

        assertNotNull(loginScreen.getLoggedInUser());

        navigator.showScreen(ViewScrollsScreen.ID);

        assertTrue(scrollScreen.isUploadEnabled());

        javax.swing.JPanel buttonPanel =
                (javax.swing.JPanel) scrollScreen.getPanel()
                        .getComponent(2);

        JButton logoutButton =
                (JButton) buttonPanel.getComponent(3);

        assertTrue(logoutButton.isVisible());

        logoutButton.doClick();

        assertNull(loginScreen.getLoggedInUser());

        assertEquals(
                MainFrame.NOT_LOGGED_IN,
                frame.getHeaderText()
        );

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );

        navigator.showScreen(ViewScrollsScreen.ID);

        assertFalse(scrollScreen.isUploadEnabled());
        assertFalse(logoutButton.isVisible());
    }

    // =========================
    // Test Helpers
    // =========================

    // =========================
    // IMP-5: Logout message
    // =========================

    @Test
    void logoutShowsMessageOnWelcomeUntilItIsShownAgain() {
        TestMainFrame frame = new TestMainFrame();
        UserManager userManager = new UserManager();
        PasswordHasher hasher = new PBKDF2PasswordHasher();
        userManager.registerUser("Chris Kwon", "chris123@example.com", "+61412345678",
                "U001", "chriskwon", hasher.hash("chriskwon"));

        Navigator navigator = GuiLauncher.setUp(frame, userManager, hasher, tempDir);
        LoginScreen loginScreen = (LoginScreen) frame.screens.get(LoginScreen.ID);
        ViewScrollsScreen scrollScreen = (ViewScrollsScreen) frame.screens.get(ViewScrollsScreen.ID);
        WelcomeScreen welcome = (WelcomeScreen) frame.screens.get(WelcomeScreen.ID);

        navigator.showScreen(LoginScreen.ID);
        ((JTextField) loginScreen.getPanel().getComponent(1)).setText("U001");
        ((JPasswordField) loginScreen.getPanel().getComponent(3)).setText("chriskwon");
        ((JButton) loginScreen.getPanel().getComponent(4)).doClick();
        navigator.showScreen(ViewScrollsScreen.ID);

        JButton logout = null;
        for (Component c : ((Container) scrollScreen.getPanel().getComponent(2)).getComponents()) {
            if (c instanceof JButton b && b.getText().equals("Logout")) {
                logout = b;
            }
        }
        assertNotNull(logout);
        logout.doClick();

        assertEquals(WelcomeScreen.ID, navigator.getCurrentScreenId());
        assertEquals(WelcomeScreen.LOGGED_OUT_MESSAGE, welcome.getMessage());

        navigator.showScreen(LoginScreen.ID);
        navigator.showScreen(WelcomeScreen.ID);

        assertEquals("", welcome.getMessage());
    }

    private static List<JTextField> findTextFields(Container container) {
        List<JTextField> fields = new ArrayList<>();

        for (Component component : container.getComponents()) {
            if (component instanceof JTextField field
                    && !(component instanceof JPasswordField)) {
                fields.add(field);
            }

            if (component instanceof Container childContainer) {
                fields.addAll(findTextFields(childContainer));
            }
        }

        return fields;
    }

    private static <T extends Component> T findComponent(
            Container container,
            Class<T> type) {

        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                return type.cast(component);
            }

            if (component instanceof Container childContainer) {
                T found = findComponent(childContainer, type);

                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    private static JButton findButton(
            Container container,
            String text) {

        for (Component component : container.getComponents()) {
            if (component instanceof JButton button
                    && text.equals(button.getText())) {
                return button;
            }

            if (component instanceof Container childContainer) {
                JButton found = findButton(childContainer, text);

                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    static class TestMainFrame extends MainFrame {

        Map<String, Screen> screens = new HashMap<>();

        @Override
        public void addScreen(Screen screen) {
            super.addScreen(screen);
            screens.put(screen.getId(), screen);
        }
    }
}