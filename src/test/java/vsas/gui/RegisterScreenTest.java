
package vsas.gui;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import javax.swing.JButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vsas.ContactValidator;
import vsas.PasswordHasher;
import vsas.UserManager;

class RegisterScreenTest {

    private Navigator navigator;
    private UserManager userManager;
    private PasswordHasher passwordHasher;
    private RegisterScreen screen;

    // =========================
    // Test Setup
    // =========================

    @BeforeEach
    void setUp() {
        MainFrame mainFrame = new MainFrame();

        navigator = new Navigator(mainFrame);
        userManager = new UserManager();

        passwordHasher = new PasswordHasher() {
            @Override
            public String hash(String raw) {
                if (raw == null || raw.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Password cannot be empty"
                    );
                }
                return "hashed-" + raw;
            }

            @Override
            public boolean matches(String raw, String hash) {
                return ("hashed-" + raw).equals(hash);
            }
        };

        navigator.registerScreen(
                new WelcomeScreen(navigator, () -> {})
        );

        screen = new RegisterScreen(
                navigator,
                userManager,
                passwordHasher
        );

        navigator.registerScreen(screen);
    }

    // =========================
    // GUI Screen Tests
    // =========================

    @Test
    void screenHasCorrectId() {
        assertEquals(RegisterScreen.ID, screen.getId());
    }

    @Test
    void screenReturnsPanel() {
        assertTrue(screen.getPanel() != null);
    }

    @Test
    void backReturnsToWelcomeScreen() {
        navigator.showScreen(RegisterScreen.ID);

        findButton("Back").doClick();

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    // =========================
    // A1: User Registration
    // =========================

    @Test
    void onShowClearsStatusMessage() {
        setTextField(0, "Alisha");
        setTextField(1, "a@test.com");
        setTextField(2, "+61412345678");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("");

        findButton("Register").doClick();

        screen.onShow();

        assertEquals("", findStatusMessage());
    }

    @Test
    void successfulRegistrationAddsUser() {
        setTextField(0, "Alisha");
        setTextField(1, "alisha@gmail.com");
        setTextField(2, "+61412345678");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("password123");

        findButton("Register").doClick();

        assertEquals(1, userManager.getUsers().size());

        assertEquals(
                "hashed-password123",
                userManager.getUsers().get(0).getPasswordHash()
        );

        assertEquals(
                "Registration successful.",
                findStatusMessage()
        );
    }

    @Test
    void duplicateIdShowsError() {
        userManager.registerUser(
                "First User",
                "first@test.com",
                "+61412345678",
                "A001",
                "first",
                "hash"
        );

        setTextField(0, "Second User");
        setTextField(1, "second@test.com");
        setTextField(2, "+14155552671");
        setTextField(3, "A001");
        setTextField(4, "second");

        findPasswordField().setText("password");

        findButton("Register").doClick();

        assertTrue(
                findStatusMessage().contains("ID already exists.")
        );

        assertEquals(1, userManager.getUsers().size());
    }

    // =========================
    // IMP1: Allow Duplicate Usernames
    // =========================

    @Test
    void duplicateUsernameIsAllowed() {
        userManager.registerUser(
                "First User",
                "first@test.com",
                "+61412345678",
                "A001",
                "sameUser",
                "hash"
        );

        setTextField(0, "Second User");
        setTextField(1, "second@test.com");
        setTextField(2, "+14155552671");
        setTextField(3, "A002");
        setTextField(4, "sameUser");

        findPasswordField().setText("password");

        findButton("Register").doClick();

        assertEquals(2, userManager.getUsers().size());

        assertEquals(
                "sameUser",
                userManager.getUsers().get(0).getUsername()
        );

        assertEquals(
                "sameUser",
                userManager.getUsers().get(1).getUsername()
        );

        assertEquals(
                "A001",
                userManager.getUsers().get(0).getId()
        );

        assertEquals(
                "A002",
                userManager.getUsers().get(1).getId()
        );

        assertEquals(
                "Registration successful.",
                findStatusMessage()
        );
    }

    // =========================
    // A1: Validation Tests
    // =========================

    @Test
    void emptyPasswordShowsError() {
        setTextField(0, "Alisha");
        setTextField(1, "a@test.com");
        setTextField(2, "+61412345678");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("");

        findButton("Register").doClick();

        assertTrue(
                findStatusMessage().contains("Password is required.")
        );

        assertTrue(userManager.getUsers().isEmpty());
    }

    @Test
    void successfulRegistrationClearsFields() {
        setTextField(0, "Alisha");
        setTextField(1, "a@test.com");
        setTextField(2, "+61412345678");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("password");

        findButton("Register").doClick();

        for (JTextField field : findTextFields()) {
            assertEquals("", field.getText());
        }

        assertEquals(
                "",
                new String(findPasswordField().getPassword())
        );
    }

    // =========================
    // IMP2: Contact Validation
    // =========================

    @Test
    void invalidEmailShowsError() {
        setTextField(0, "Alisha");
        setTextField(1, "invalid-email");
        setTextField(2, "+61412345678");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("password123");

        findButton("Register").doClick();

        assertTrue(
                findStatusMessage().contains(
                        "Invalid email address format."
                )
        );

        assertTrue(userManager.getUsers().isEmpty());
    }

    @Test
    void invalidPhoneShowsError() {
        setTextField(0, "Alisha");
        setTextField(1, "alisha@gmail.com");
        setTextField(2, "0412345678");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("password123");

        findButton("Register").doClick();

        assertTrue(
                findStatusMessage().contains(
                        "Phone number must use international format, "
                                + "e.g. +61412345678."
                )
        );

        assertTrue(userManager.getUsers().isEmpty());
    }

    @Test
    void invalidCountryCodeShowsError() {
        setTextField(0, "Alisha");
        setTextField(1, "alisha@gmail.com");
        setTextField(2, "+999123456789");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("password123");

        findButton("Register").doClick();

        assertTrue(
                findStatusMessage().contains(
                        "Invalid international phone number."
                )
        );

        assertTrue(userManager.getUsers().isEmpty());
    }

    @Test
    void validInternationalPhoneRegistrationSucceeds() {
        setTextField(0, "Alisha");
        setTextField(1, "alisha@gmail.com");
        setTextField(2, "+821012345678");
        setTextField(3, "A001");
        setTextField(4, "alisha");

        findPasswordField().setText("password123");

        findButton("Register").doClick();

        assertEquals(1, userManager.getUsers().size());

        assertEquals(
                "+821012345678",
                userManager.getUsers().get(0).getPhone()
        );

        assertEquals(
                "Registration successful.",
                findStatusMessage()
        );
    }

    // =========================
    // Multiple Validation Error Tests
    // =========================

    @Test
    void multipleInvalidFieldsShowAllErrors() {
        setTextField(0, "Alice2");
        setTextField(1, "invalid-email");
        setTextField(2, "0412345678");
        setTextField(3, "A001");
        setTextField(4, "alice");

        findPasswordField().setText("");

        findButton("Register").doClick();

        String message = findStatusMessage();

        assertTrue(
                message.contains(
                        ContactValidator.FULL_NAME_CHARACTERS_MESSAGE
                )
        );

        assertTrue(
                message.contains("Invalid email address format.")
        );

        assertTrue(
                message.contains(
                        "Phone number must use international format, "
                                + "e.g. +61412345678."
                )
        );

        assertTrue(message.contains("Password is required."));
        assertTrue(userManager.getUsers().isEmpty());
    }

    @Test
    void allEmptyFieldsShowSixErrors() {
        findButton("Register").doClick();

        String message = findStatusMessage();

        assertTrue(
                message.contains(ContactValidator.FULL_NAME_REQUIRED)
        );
        assertTrue(message.contains("Email is required."));
        assertTrue(message.contains("Phone number is required."));
        assertTrue(message.contains("User ID is required."));
        assertTrue(message.contains("Username is required."));
        assertTrue(message.contains("Password is required."));

        assertTrue(userManager.getUsers().isEmpty());
    }

    // =========================
    // Test Helpers
    // =========================

    private JButton findButton(String text) {
        return findComponent(
                screen.getPanel(),
                JButton.class,
                button -> button.getText().equals(text)
        );
    }

    private JPasswordField findPasswordField() {
        return findComponent(
                screen.getPanel(),
                JPasswordField.class,
                field -> true
        );
    }

    private void setTextField(int index, String value) {
        findTextFields().get(index).setText(value);
    }

    private List<JTextField> findTextFields() {
        List<JTextField> fields = new ArrayList<>();

        collectTextFields(screen.getPanel(), fields);

        fields.removeIf(
                field -> field instanceof JPasswordField
        );

        return fields;
    }

    private void collectTextFields(
            Container container,
            List<JTextField> fields) {

        for (Component component : container.getComponents()) {
            if (component instanceof JTextField) {
                fields.add((JTextField) component);
            }

            if (component instanceof Container childContainer) {
                collectTextFields(childContainer, fields);
            }
        }
    }

    private String findStatusMessage() {
        return screen.getStatusMessage();
    }

    private <T extends Component> T findComponent(
            Container container,
            Class<T> type,
            Predicate<T> test) {

        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                T result = type.cast(component);

                if (test.test(result)) {
                    return result;
                }
            }

            if (component instanceof Container childContainer) {
                T result = findComponent(
                        childContainer,
                        type,
                        test
                );

                if (result != null) {
                    return result;
                }
            }
        }

        return null;
    }
}