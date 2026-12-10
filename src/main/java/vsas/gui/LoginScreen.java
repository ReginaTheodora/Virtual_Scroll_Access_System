package vsas.gui;

import java.awt.GridLayout;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import vsas.User;
import vsas.UserManager;
import vsas.LoginMessages;
import vsas.PasswordHasher;

public class LoginScreen implements Screen {

    public static final String ID = "login";

    private final JPanel panel =
            new JPanel(new GridLayout(5, 2, 10, 10));

    private final JTextField userIdField =
            new JTextField();

    private final JPasswordField passwordField =
            new JPasswordField();

    private final JLabel messageLabel =
            new JLabel("");

    private final JButton continueButton =
            new JButton("Continue to Scrolls");

    private final Navigator navigator;
    private final UserManager userManager;
    private final PasswordHasher passwordHasher;

    private User loggedInUser;

    //Notify the GUI when a user logs in successfully
    private Consumer<User> onLoginSuccess = user -> {};

    //Set the action to perform after a successful login
    public void setOnLoginSuccess(Consumer<User> onLoginSuccess) {
        this.onLoginSuccess = java.util.Objects.requireNonNull(onLoginSuccess, "onLoginSuccess cannot be null");
    }

    public LoginScreen(Navigator navigator,
                       UserManager userManager,
                       PasswordHasher passwordHasher) {

        this.navigator = navigator;
        this.userManager = userManager;
        this.passwordHasher = passwordHasher;

        // IMP3: Login using unique User ID
        // IMP-7: remind users to log in with their ID, not their username
        panel.add(FieldHints.labelWithHint("User ID:", FieldHints.LOGIN_USER_ID_HINT));
        panel.add(userIdField);

        panel.add(new JLabel("Password:"));
        panel.add(passwordField);

        JButton loginButton = new JButton("Login");
        JButton backButton = new JButton("Back");

        panel.add(loginButton);
        panel.add(backButton);

        panel.add(new JLabel("Status:"));
        panel.add(messageLabel);
        panel.add(continueButton);
        continueButton.setEnabled(false);

        loginButton.addActionListener(e -> loginUser());

        backButton.addActionListener(e ->
                navigator.showScreen(WelcomeScreen.ID)
        );

        continueButton.addActionListener(e -> {
            if (loggedInUser != null) {
                navigator.showScreen(ViewScrollsScreen.ID);
            }
        });
    }

    private void loginUser() {
        char[] passwordChars = passwordField.getPassword();

        loggedInUser = null;

        try {
            String password = new String(passwordChars);

            // IMP-5: say exactly which field is missing before trying to log in
            Optional<String> missing =
                    LoginMessages.missingFields(userIdField.getText(), password);

            if (missing.isPresent()) {
                messageLabel.setText(missing.get());
                continueButton.setEnabled(false);
                return;   // the finally block still clears the password
            }

            Optional<User> result = userManager.loginUser(
                    userIdField.getText(),
                    password,
                    passwordHasher
            );

            if (result.isPresent()) {
                loggedInUser = result.get();

                messageLabel.setText(
                        "Welcome, " + loggedInUser.getUsername() + "!"
                );

                //Update the GUI with the logged-in user information
                onLoginSuccess.accept(loggedInUser);
            } else {
                // IMP-5: same message for a wrong ID or a wrong password
                messageLabel.setText(LoginMessages.INVALID_CREDENTIALS);
            }

            continueButton.setEnabled(result.isPresent());

        } finally {
            Arrays.fill(passwordChars, '\0');
            passwordField.setText("");
        }
    }

    public User getLoggedInUser() {
        return loggedInUser;
    }

    // A7: Clear the authenticated user
    public void logout() {
        loggedInUser = null;
        userIdField.setText("");
        passwordField.setText("");
        messageLabel.setText("");
        continueButton.setEnabled(false);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public JPanel getPanel() {
        return panel;
    }

    @Override
    public void onShow() {
        messageLabel.setText("");
        userIdField.setText("");
        passwordField.setText("");
        continueButton.setEnabled(loggedInUser != null);
        //loggedInUser = null;
    }

    String getStatusMessage() {
        return messageLabel.getText();
    }
}
