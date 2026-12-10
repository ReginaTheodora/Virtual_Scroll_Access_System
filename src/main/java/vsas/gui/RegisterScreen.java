
package vsas.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

import vsas.Avatar;
import vsas.ContactValidator;
import vsas.PasswordHasher;
import vsas.User;
import vsas.UserManager;

public class RegisterScreen implements Screen {

    public static final String ID = "register";

    private final JPanel panel = new JPanel(new BorderLayout(10, 10));
    private final JPanel formPanel = new JPanel(new GridLayout(8, 2, 10, 10));   // IMP-6: +1 row for Avatar

    private final JTextField fullNameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField idField = new JTextField();
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();

    // IMP-6: optional avatar, Default unless the user picks one
    private final JComboBox<Avatar> avatarChooser = AvatarChooser.create();

    private final JLabel messageLabel = new JLabel("");

    private final Navigator navigator;
    private final UserManager userManager;
    private final PasswordHasher passwordHasher;

    private Consumer<User> onRegistrationSuccess = user -> {};

    public RegisterScreen(
            Navigator navigator,
            UserManager userManager,
            PasswordHasher passwordHasher) {

        this.navigator = navigator;
        this.userManager = userManager;
        this.passwordHasher = passwordHasher;

        formPanel.add(new JLabel("Full Name:"));
        formPanel.add(fullNameField);

        formPanel.add(new JLabel("Email:"));
        formPanel.add(emailField);

        formPanel.add(new JLabel("Phone:"));
        formPanel.add(phoneField);

        formPanel.add(FieldHints.labelWithHint(
                "User ID:", FieldHints.USER_ID_HINT));
        formPanel.add(idField);

        formPanel.add(FieldHints.labelWithHint(
                "Username:", FieldHints.USERNAME_HINT));
        formPanel.add(usernameField);

        formPanel.add(new JLabel("Password:"));
        formPanel.add(passwordField);

        // IMP-6: choose an avatar (above the buttons)
        formPanel.add(new JLabel("Avatar:"));
        formPanel.add(avatarChooser);

        JButton registerButton = new JButton("Register");
        JButton backButton = new JButton("Back");

        formPanel.add(registerButton);
        formPanel.add(backButton);

        JPanel statusPanel = new JPanel(new BorderLayout(10, 10));
        statusPanel.add(new JLabel("Status:"), BorderLayout.WEST);

        messageLabel.setVerticalAlignment(JLabel.TOP);

        JScrollPane statusScrollPane = new JScrollPane(messageLabel);
        statusScrollPane.setBorder(null);
        statusScrollPane.setVerticalScrollBarPolicy(
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        statusScrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        statusPanel.add(statusScrollPane, BorderLayout.CENTER);

        panel.add(formPanel, BorderLayout.CENTER);
        panel.add(statusPanel, BorderLayout.SOUTH);

        statusPanel.setPreferredSize(
                new java.awt.Dimension(0, 180));

        registerButton.addActionListener(e -> registerUser());

        backButton.addActionListener(
                e -> navigator.showScreen(WelcomeScreen.ID));
    }

    public void setOnRegistrationSuccess(Consumer<User> callback) {
        this.onRegistrationSuccess = Objects.requireNonNull(callback);
    }

    private void registerUser() {

        char[] passwordChars = passwordField.getPassword();

        try {
            List<String> errors = new ArrayList<>();

            String fullName = fullNameField.getText();
            String email = emailField.getText();
            String phone = phoneField.getText();
            String userId = idField.getText();
            String username = usernameField.getText();

            try {
                fullName = ContactValidator.validateFullName(fullName);
            } catch (IllegalArgumentException ex) {
                errors.add(ex.getMessage());
            }

            try {
                ContactValidator.validateEmail(email);
            } catch (IllegalArgumentException ex) {
                errors.add(ex.getMessage());
            }

            try {
                ContactValidator.validatePhone(phone);
            } catch (IllegalArgumentException ex) {
                errors.add(ex.getMessage());
            }

            if (userId.isBlank()) {
                errors.add("User ID is required.");
            } else if (userManager.findById(userId).isPresent()) {
                errors.add("ID already exists.");
            }

            if (username.isBlank()) {
                errors.add("Username is required.");
            }

            if (passwordChars.length == 0) {
                errors.add("Password is required.");
            }

            if (!errors.isEmpty()) {
                showValidationErrors(errors);
                return;
            }

            String rawPassword = new String(passwordChars);
            String passwordHash = passwordHasher.hash(rawPassword);

            User newUser = userManager.registerUser(
                    fullName,
                    email,
                    phone,
                    userId,
                    username,
                    passwordHash
            );

            // IMP-6: apply the chosen avatar before the user is saved
            userManager.updateAvatar(newUser, AvatarChooser.selected(avatarChooser));

            onRegistrationSuccess.accept(newUser);

            messageLabel.setText("Registration successful.");
            clearFields();

        } catch (IllegalArgumentException ex) {
            messageLabel.setText(ex.getMessage());
        } finally {
            Arrays.fill(passwordChars, '\0');
        }
    }

    private void showValidationErrors(List<String> errors) {

        StringBuilder html = new StringBuilder("<html>");

        for (String error : errors) {
            html.append(escapeHtml(error));
            html.append("<br>");
        }

        html.append("</html>");

        messageLabel.setText(html.toString());
    }

    private String escapeHtml(String text) {
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private void clearFields() {
        avatarChooser.setSelectedItem(Avatar.DEFAULT);
        fullNameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        idField.setText("");
        usernameField.setText("");
        passwordField.setText("");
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
    }

    void chooseAvatar(Avatar avatar) {
        avatarChooser.setSelectedItem(avatar);
    }

    Avatar getChosenAvatar() {
        return AvatarChooser.selected(avatarChooser);
    }

    String getStatusMessage() {
        return messageLabel.getText();
    }
}
