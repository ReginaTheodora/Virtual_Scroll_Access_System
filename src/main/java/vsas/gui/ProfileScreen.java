
package vsas.gui;

import java.awt.GridLayout;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import vsas.Avatar;
import vsas.ContactValidator;
import vsas.PasswordHasher;
import vsas.Role;
import vsas.User;
import vsas.UserManager;

public class ProfileScreen implements Screen {

    public static final String ID = "profile";

    private final JPanel panel =
            new JPanel(new GridLayout(12, 2, 10, 10));   // IMP-7: +2 rows for User ID and Username; IMP-6: +1 avatar

    // IMP-7: shown read-only (A4 doesn't allow changing them); labels, not text fields
    private final JLabel userIdValue = new JLabel("");
    private final JLabel usernameValue = new JLabel("");

    private final JTextField fullNameField = new JTextField();
    private final JComboBox<Avatar> avatarChooser = AvatarChooser.create();   // IMP-6
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();

    private final JPasswordField currentPasswordField =
            new JPasswordField();

    private final JPasswordField newPasswordField =
            new JPasswordField();

    private final JLabel messageLabel = new JLabel("");

    private final Navigator navigator;
    private final UserManager userManager;
    private final PasswordHasher passwordHasher;
    private final Supplier<User> currentUserSupplier;

    private Consumer<User> onProfileUpdated = user -> {};

    public ProfileScreen(
            Navigator navigator,
            UserManager userManager,
            PasswordHasher passwordHasher,
            Supplier<User> currentUserSupplier) {

        this.navigator = Objects.requireNonNull(navigator);
        this.userManager = Objects.requireNonNull(userManager);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.currentUserSupplier =
                Objects.requireNonNull(currentUserSupplier);

        // IMP-7: explain the difference between User ID and Username
        panel.add(FieldHints.labelWithHint("User ID:", FieldHints.USER_ID_HINT));
        panel.add(userIdValue);
        panel.add(FieldHints.labelWithHint("Username:", FieldHints.USERNAME_HINT));
        panel.add(usernameValue);

        // IMP-6: change avatar (saved with Save Profile)
        panel.add(new JLabel("Avatar:"));
        panel.add(avatarChooser);

        panel.add(new JLabel("Full Name:"));
        panel.add(fullNameField);

        panel.add(new JLabel("Email:"));
        panel.add(emailField);

        panel.add(new JLabel("Phone:"));
        panel.add(phoneField);

        JButton saveProfileButton =
                new JButton("Save Profile");

        panel.add(saveProfileButton);
        panel.add(new JLabel(""));

        panel.add(new JLabel("Current Password:"));
        panel.add(currentPasswordField);

        panel.add(new JLabel("New Password:"));
        panel.add(newPasswordField);

        JButton changePasswordButton =
                new JButton("Change Password");

        panel.add(changePasswordButton);
        panel.add(new JLabel(""));

        panel.add(new JLabel("Status:"));
        panel.add(messageLabel);

        JButton backButton = new JButton("Back");

        panel.add(backButton);
        panel.add(new JLabel(""));

        saveProfileButton.addActionListener(
                e -> saveProfile()
        );

        changePasswordButton.addActionListener(
                e -> changePassword()
        );

        backButton.addActionListener(e ->
                navigator.showScreen(ViewScrollsScreen.ID)
        );
    }

    public void setOnProfileUpdated(
            Consumer<User> onProfileUpdated) {

        this.onProfileUpdated =
                Objects.requireNonNull(onProfileUpdated);
    }

    private User getEditableUser() {
        User user = currentUserSupplier.get();

        if (user == null || user.getRole() != Role.USER) {
            return null;
        }

        return user;
    }

    private void saveProfile() {
        User user = getEditableUser();

        if (user == null) {
            messageLabel.setText("Please log in first.");
            return;
        }

        try {
            // IMP-7: check and tidy the full name (blank still gets "All profile fields are required.")
            String fullName = fullNameField.getText();

            if (!fullName.isBlank()) {
                fullName = ContactValidator.validateFullName(fullName);
            }

            userManager.updateProfile(
                    user,
                    fullName,
                    emailField.getText(),
                    phoneField.getText()
            );

            // IMP-6: save the chosen avatar too (only after the profile fields passed validation)
            userManager.updateAvatar(user, AvatarChooser.selected(avatarChooser));

            onProfileUpdated.accept(user);

            messageLabel.setText(
                    "Profile updated successfully."
            );

        } catch (RuntimeException ex) {
            messageLabel.setText(
                    "Failed to update profile: " + ex.getMessage()
            );
        }
    }

    private void changePassword() {
        User user = getEditableUser();

        if (user == null) {
            messageLabel.setText("Please log in first.");
            return;
        }

        char[] currentChars =
                currentPasswordField.getPassword();

        char[] newChars =
                newPasswordField.getPassword();

        try {
            userManager.changePassword(
                    user,
                    new String(currentChars),
                    new String(newChars),
                    passwordHasher
            );

            onProfileUpdated.accept(user);

            messageLabel.setText(
                    "Password changed successfully."
            );

        } catch (RuntimeException ex) {
            messageLabel.setText(
                    "Failed to change password: " + ex.getMessage()
            );

        } finally {
            Arrays.fill(currentChars, '\0');
            Arrays.fill(newChars, '\0');

            currentPasswordField.setText("");
            newPasswordField.setText("");
        }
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
        User user = getEditableUser();

        messageLabel.setText("");
        currentPasswordField.setText("");
        newPasswordField.setText("");

        if (user == null) {
            userIdValue.setText("");
            usernameValue.setText("");
            avatarChooser.setSelectedItem(Avatar.DEFAULT);
            fullNameField.setText("");
            emailField.setText("");
            phoneField.setText("");
            messageLabel.setText("Please log in first.");
            return;
        }

        userIdValue.setText(user.getId());
        usernameValue.setText(user.getUsername());
        avatarChooser.setSelectedItem(user.getAvatar());
        fullNameField.setText(user.getFullName());
        emailField.setText(user.getEmail());
        phoneField.setText(user.getPhone());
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