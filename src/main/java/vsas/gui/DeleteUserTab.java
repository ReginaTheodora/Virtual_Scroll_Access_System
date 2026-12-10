package vsas.gui;

import java.awt.FlowLayout;
import java.util.Objects;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import vsas.AdminUserService;
import vsas.User;

/** B3: "Delete User" tab on the Admin Panel. */
public class DeleteUserTab {

    private final JPanel panel = new JPanel(new FlowLayout());

    final JTextField idField = new JTextField(15);
    private final JLabel statusLabel = new JLabel(" ");

    private final AdminUserService service;
    private final Supplier<User> currentUserSupplier;
    private final Runnable onDeleted;
    // B3: dialogs are swappable so tests never block (same as ViewScrollsScreen)
    private Dialogs dialogs = Dialogs.SWING;

    public DeleteUserTab(
            AdminUserService service,
            Supplier<User> currentUserSupplier,
            Runnable onDeleted) {

        this.service = Objects.requireNonNull(service, "service");
        this.currentUserSupplier = Objects.requireNonNull(currentUserSupplier, "currentUserSupplier");
        this.onDeleted = Objects.requireNonNull(onDeleted, "onDeleted");

        JButton deleteButton = new JButton("Delete User");
        deleteButton.addActionListener(e -> confirmAndDelete());

        panel.add(new JLabel("User ID to delete:"));
        panel.add(idField);
        panel.add(deleteButton);
        panel.add(statusLabel);
    }

    // asks "Are you sure?" before deleting
    void confirmAndDelete() {
        String id = idField.getText().trim();
        if (id.isEmpty()) {
            statusLabel.setText("Please enter a user ID.");
            return;
        }

        // B3: warn that the user's scrolls will be deleted too
        int owned = service.countScrollsOwnedBy(id);
        String scrollWarning = owned == 0 ? ""
                : "\nTheir " + owned + (owned == 1 ? " scroll" : " scrolls")
                        + " will also be deleted.";

                boolean confirmed = dialogs.confirm(
                panel,
                "Delete user '" + id + "'?" + scrollWarning + "\nThis cannot be undone."
        );

        if (confirmed) {
            statusLabel.setText(delete(id));
        }
    }

    // does the actual delete and returns the message to show.
    // kept separate from pop-ups so it can be tested without clicking.
    String delete(String id) {
        try {
            User removed = service.deleteUser(currentUserSupplier.get(), id);
            idField.setText("");
            onDeleted.run();   // refresh the Users tab
            return "Deleted user: " + removed.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return "Could not delete user: " + ex.getMessage();
        }
    }

    void setDialogs(Dialogs dialogs) {
        this.dialogs = dialogs;
    }

    String getStatus() {
        return statusLabel.getText();
    }

    public JPanel getPanel() {
        return panel;
    }
}