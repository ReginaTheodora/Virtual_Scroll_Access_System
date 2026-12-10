package vsas.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import vsas.AdminUserDirectory;
import vsas.User;
import vsas.UserSummary;

/**
 * Admin-only area (B1). Starts with a "Users" tab listing every account;
 * other admin stories (B2/B3/B4) can add their own tabs with {@link #addTab}.
 */
public class AdminScreen implements Screen {

    public static final String ID = "admin";
    public static final String USERS_TAB = "Users";

    static final String[] USER_COLUMNS = {"User ID", "Username", "Full Name", "Email", "Phone", "Role"};

    private final JPanel panel = new JPanel(new BorderLayout());
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel messageLabel = new JLabel(" ");

    // Read-only table: admins can look but not edit cells here
    private final DefaultTableModel usersModel = new DefaultTableModel(USER_COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final AdminUserDirectory directory;
    private final Supplier<User> currentUserSupplier;

    public AdminScreen(
            Navigator navigator,
            AdminUserDirectory directory,
            Supplier<User> currentUserSupplier) {

        Objects.requireNonNull(navigator, "navigator");
        this.directory = Objects.requireNonNull(directory, "directory");
        this.currentUserSupplier = Objects.requireNonNull(currentUserSupplier, "currentUserSupplier");

        JTable usersTable = new JTable(usersModel);
        usersTable.getTableHeader().setReorderingAllowed(false);

        JPanel usersTab = new JPanel(new BorderLayout());
        usersTab.add(new JScrollPane(usersTable), BorderLayout.CENTER);
        tabs.addTab(USERS_TAB, usersTab);

        JPanel top = new JPanel(new BorderLayout());
        top.add(new JLabel("Admin Panel"), BorderLayout.WEST);
        top.add(messageLabel, BorderLayout.EAST);

        JButton backButton = new JButton("Back to Scrolls");
        backButton.addActionListener(e -> navigator.showScreen(ViewScrollsScreen.ID));
        JPanel bottom = new JPanel(new FlowLayout());
        bottom.add(backButton);

        panel.add(top, BorderLayout.NORTH);
        panel.add(tabs, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
    }

    /** For other admin features (e.g. B2 create users, B3 delete users) to add a tab. */
    public void addTab(String title, JComponent content) {
        tabs.addTab(Objects.requireNonNull(title, "title"), Objects.requireNonNull(content, "content"));
    }

    /** Reloads the user list, re-checking that the current user is an admin. */
    void refreshUsers() {
        usersModel.setRowCount(0);
        try {
            List<UserSummary> summaries = directory.listUsers(currentUserSupplier.get());
            for (UserSummary user : summaries) {
                usersModel.addRow(new Object[] {
                        user.id(), user.username(), user.fullName(),
                        user.email(), user.phone(), user.role().getDisplayName()
                });
            }
            messageLabel.setText(summaries.size() + (summaries.size() == 1 ? " user" : " users"));
        } catch (IllegalStateException ex) {
            messageLabel.setText(ex.getMessage());   // not an admin: show why, list nothing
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
        refreshUsers();
    }

    // Test helpers
    int getUserRowCount() {
        return usersModel.getRowCount();
    }

    Object getUserCell(int row, int column) {
        return usersModel.getValueAt(row, column);
    }

    boolean isUserCellEditable(int row, int column) {
        return usersModel.isCellEditable(row, column);
    }

    String getMessage() {
        return messageLabel.getText();
    }

    List<String> getTabTitles() {
        List<String> titles = new ArrayList<>();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            titles.add(tabs.getTitleAt(i));
        }
        return titles;
    }
}
