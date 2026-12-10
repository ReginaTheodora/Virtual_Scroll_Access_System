package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import javax.swing.JLabel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vsas.AdminUserDirectory;
import vsas.Role;
import vsas.ScrollManager;
import vsas.User;
import vsas.UserManager;

/** B1: the Admin Panel. Tables and tabs work headless, so nothing is skipped. */
class AdminScreenTest {

    private static final User ADMIN = new User("Administrator", "", "", "admin", "admin", "admin-hash", Role.ADMIN);

    private UserManager users;
    private Navigator navigator;
    private User currentUser;
    private AdminScreen screen;

    @BeforeEach
    void setUp() {
        users = new UserManager();
        users.addUser(ADMIN);
        users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "alice-hash");

        navigator = new Navigator(new MainFrame());
        currentUser = ADMIN;
        screen = new AdminScreen(navigator, new AdminUserDirectory(users), () -> currentUser);
        navigator.registerScreen(screen);
    }

    @Test
    void adminSeesEveryUserWithAllColumns() {
        screen.onShow();

        assertEquals(2, screen.getUserRowCount());
        assertEquals(List.of("User ID", "Username", "Full Name", "Email", "Phone", "Role"),
                List.of(AdminScreen.USER_COLUMNS));
        assertEquals("U1", screen.getUserCell(1, 0));
        assertEquals("alice", screen.getUserCell(1, 1));
        assertEquals("Alice Smith", screen.getUserCell(1, 2));
        assertEquals("alice@email.com", screen.getUserCell(1, 3));
        assertEquals("+61412345678", screen.getUserCell(1, 4));
        assertEquals("User", screen.getUserCell(1, 5));
        assertEquals("Admin", screen.getUserCell(0, 5));
        assertEquals("2 users", screen.getMessage());
    }

    @Test
    void noCellEverShowsAPasswordHash() {
        screen.onShow();

        for (int row = 0; row < screen.getUserRowCount(); row++) {
            for (int col = 0; col < AdminScreen.USER_COLUMNS.length; col++) {
                assertFalse(String.valueOf(screen.getUserCell(row, col)).contains("hash"));
            }
        }
    }

    @Test
    void tableIsReadOnly() {
        screen.onShow();

        for (int col = 0; col < AdminScreen.USER_COLUMNS.length; col++) {
            assertFalse(screen.isUserCellEditable(0, col));
        }
    }

    @Test
    void normalUserSeesNoUsers() {
        currentUser = users.findById("U1").orElseThrow();

        screen.onShow();

        assertEquals(0, screen.getUserRowCount());
        assertEquals(AdminUserDirectory.ADMINS_ONLY_MESSAGE, screen.getMessage());
    }

    @Test
    void guestAndNobodySeeNoUsers() {
        currentUser = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);
        screen.onShow();
        assertEquals(0, screen.getUserRowCount());

        currentUser = null;
        screen.onShow();
        assertEquals(0, screen.getUserRowCount());
        assertEquals(AdminUserDirectory.ADMINS_ONLY_MESSAGE, screen.getMessage());
    }

    @Test
    void listRefreshesEachTimeTheScreenIsShown() {
        screen.onShow();
        users.registerUser("Bob Jones", "bob@email.com", "+61412345679", "U2", "bob", "bob-hash");

        screen.onShow();

        assertEquals(3, screen.getUserRowCount());
        assertEquals("3 users", screen.getMessage());
    }

    @Test
    void switchingFromAdminToNormalUserClearsTheTable() {
        screen.onShow();
        currentUser = users.findById("U1").orElseThrow();

        screen.onShow();

        assertEquals(0, screen.getUserRowCount());
    }

    @Test
    void singleUserMessageIsSingular() {
        UserManager onlyAdmin = new UserManager();
        onlyAdmin.addUser(ADMIN);
        AdminScreen single = new AdminScreen(navigator, new AdminUserDirectory(onlyAdmin), () -> ADMIN);

        single.onShow();

        assertEquals("1 user", single.getMessage());
    }

    @Test
    void otherAdminFeaturesCanAddTabs() {
        screen.addTab("Create Users", new JLabel("B2 goes here"));

        assertEquals(List.of(AdminScreen.USERS_TAB, "Create Users"), screen.getTabTitles());
        assertThrows(NullPointerException.class, () -> screen.addTab(null, new JLabel()));
        assertThrows(NullPointerException.class, () -> screen.addTab("x", null));
    }

    @Test
    void backButtonReturnsToScrolls() {
        navigator.registerScreen(new ViewScrollsScreen(navigator, new ScrollManager()));
        navigator.showScreen(AdminScreen.ID);

        TestComponents.button(screen.getPanel(), "Back to Scrolls").doClick();

        assertEquals(ViewScrollsScreen.ID, navigator.getCurrentScreenId());
    }

    @Test
    void constructorRejectsNulls() {
        AdminUserDirectory directory = new AdminUserDirectory(users);
        assertThrows(NullPointerException.class, () -> new AdminScreen(null, directory, () -> ADMIN));
        assertThrows(NullPointerException.class, () -> new AdminScreen(navigator, null, () -> ADMIN));
        assertThrows(NullPointerException.class, () -> new AdminScreen(navigator, directory, null));
    }
}
