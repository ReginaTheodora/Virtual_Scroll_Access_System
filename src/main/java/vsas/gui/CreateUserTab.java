package vsas.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Objects;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import vsas.AdminUserService;
import vsas.Role;
import vsas.User;

/** B2: "Create User" tab on the Admin Panel. */
public class CreateUserTab {

    private final JPanel panel = new JPanel(new BorderLayout());

    final JTextField fullNameField = new JTextField(20);
    final JTextField emailField = new JTextField(20);
    final JTextField phoneField = new JTextField(20);
    final JTextField idField = new JTextField(20);
    final JTextField usernameField = new JTextField(20);
    final JPasswordField passwordField = new JPasswordField(20);
    final JComboBox<Role> roleBox = new JComboBox<>(new Role[] {Role.USER, Role.ADMIN});

    private final JLabel statusLabel = new JLabel(" ");

    private final AdminUserService service;
    private final Supplier<User> currentUserSupplier;
    private final Runnable onCreated;

    public CreateUserTab(
            AdminUserService service,
            Supplier<User> currentUserSupplier,
            Runnable onCreated) {

        this.service = Objects.requireNonNull(service, "service");
        this.currentUserSupplier = Objects.requireNonNull(currentUserSupplier, "currentUserSupplier");
        this.onCreated = Objects.requireNonNull(onCreated, "onCreated");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Full Name:"));
        form.add(fullNameField);
        form.add(new JLabel("Email:"));
        form.add(emailField);
        form.add(new JLabel("Phone:"));
        form.add(phoneField);
        form.add(new JLabel("User ID:"));
        form.add(idField);
        form.add(new JLabel("Username:"));
        form.add(usernameField);
        form.add(new JLabel("Password:"));
        form.add(passwordField);
        form.add(new JLabel("Role:"));
        form.add(roleBox);

        JButton createButton = new JButton("Create User");
        createButton.addActionListener(e -> statusLabel.setText(submit()));

        JPanel bottom = new JPanel(new FlowLayout());
        bottom.add(createButton);
        bottom.add(statusLabel);

        panel.add(form, BorderLayout.NORTH);
        panel.add(bottom, BorderLayout.CENTER);
    }

    // does the actual create and returns the message to show.
    // kept separate from the button so it can be tested without clicking.
    String submit() {
        try {
            User created = service.createUser(
                    currentUserSupplier.get(),
                    fullNameField.getText(),
                    emailField.getText(),
                    phoneField.getText(),
                    idField.getText(),
                    usernameField.getText(),
                    new String(passwordField.getPassword()),
                    (Role) roleBox.getSelectedItem()
            );
            clearFields();
            onCreated.run();   // refresh the Users tab
            return "Created " + created.getRole().getDisplayName() + ": " + created.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return "Could not create user: " + ex.getMessage();
        }
    }

    private void clearFields() {
        fullNameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        idField.setText("");
        usernameField.setText("");
        passwordField.setText("");
        roleBox.setSelectedItem(Role.USER);
    }

    public JPanel getPanel() {
        return panel;
    }
}