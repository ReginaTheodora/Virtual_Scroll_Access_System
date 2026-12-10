package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Container;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vsas.AdminUserDirectory;
import vsas.Role;
import vsas.ScrollManager;
import vsas.User;
import vsas.UserManager;

/** B1: the Admin Panel button on View Scrolls is only for admins. */
class ViewScrollsScreenAdminTest {

    private static final User ADMIN = new User("Administrator", "", "", "admin", "admin", "h", Role.ADMIN);
    private static final User ALICE = new User("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h", Role.USER);
    private static final User GUEST = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);

    private Navigator navigator;
    private User currentUser;
    private ViewScrollsScreen screen;

    @BeforeEach
    void setUp() {
        navigator = new Navigator(new MainFrame());
        screen = new ViewScrollsScreen(navigator, new ScrollManager());
        screen.setUploadService(null, () -> currentUser);
        navigator.registerScreen(screen);

        UserManager users = new UserManager();
        users.addUser(ADMIN);
        navigator.registerScreen(new AdminScreen(navigator, new AdminUserDirectory(users), () -> currentUser));
        navigator.showScreen(ViewScrollsScreen.ID);
    }

    private void showAs(User user) {
        currentUser = user;
        screen.onShow();
    }

    @Test
    void buttonIsVisibleOnlyForAdmins() {
        showAs(GUEST);
        assertFalse(screen.isAdminPanelVisible());

        showAs(null);
        assertFalse(screen.isAdminPanelVisible());

        showAs(ALICE);
        assertFalse(screen.isAdminPanelVisible());

        showAs(ADMIN);
        assertTrue(screen.isAdminPanelVisible());
    }

    @Test
    void adminClickingTheButtonOpensTheAdminPanel() {
        showAs(ADMIN);

        TestComponents.button(screen.getPanel(), "Admin Panel").doClick();

        assertEquals(AdminScreen.ID, navigator.getCurrentScreenId());
    }

    @Test
    void normalUserCannotReachTheAdminPanelEvenIfAsked() {
        showAs(ALICE);

        screen.openAdminPanel();

        assertEquals(ViewScrollsScreen.ID, navigator.getCurrentScreenId());
    }

    @Test
    void guestCannotReachTheAdminPanelEvenIfAsked() {
        showAs(GUEST);

        screen.openAdminPanel();

        assertEquals(ViewScrollsScreen.ID, navigator.getCurrentScreenId());
    }

    @Test
    void doesNothingIfAdminPanelIsNotRegistered() {
        Navigator bare = new Navigator(new MainFrame());
        ViewScrollsScreen alone = new ViewScrollsScreen(bare, new ScrollManager());
        alone.setUploadService(null, () -> ADMIN);
        bare.registerScreen(alone);
        bare.showScreen(ViewScrollsScreen.ID);

        alone.openAdminPanel();

        assertEquals(ViewScrollsScreen.ID, bare.getCurrentScreenId());
    }

    @Test
    void buttonSitsInTheTopBarNotTheBottomRow() {
        Container topBar = (Container) screen.getPanel().getComponent(0);
        Container bottomRow = (Container) screen.getPanel().getComponent(2);   // existing tests rely on this row's buttons

        assertNotNull(TestComponents.button(topBar, "Admin Panel"));
        assertNull(TestComponents.button(bottomRow, "Admin Panel"));
    }
}
