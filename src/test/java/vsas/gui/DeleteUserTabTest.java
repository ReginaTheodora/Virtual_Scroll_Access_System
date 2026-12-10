package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vsas.AdminUserService;
import vsas.PasswordHasher;
import vsas.Role;
import vsas.Scroll;
import vsas.ScrollManager;
import vsas.User;
import vsas.UserManager;

class DeleteUserTabTest {

    private static final PasswordHasher FAKE_HASHER = new PasswordHasher() {
        @Override
        public String hash(String raw) {
            return "hashed:" + raw;
        }

        @Override
        public boolean matches(String raw, String hash) {
            return hash.equals("hashed:" + raw);
        }
    };

    /** Answers "Are you sure?" instantly and records what was asked. */
    private static class FakeDialogs implements Dialogs {
        boolean confirmAnswer = true;
        final List<String> confirmations = new ArrayList<>();

        @Override
        public String askText(Component parent, String message) {
            return null;
        }

        @Override
        public boolean confirm(Component parent, String message) {
            confirmations.add(message);
            return confirmAnswer;
        }

        @Override
        public void showMessage(Component parent, String message) {
        }
    }

    private final User admin = new User("Admin One", "admin@example.com", "+61412345678",
        "A1", "admin", "hash", Role.ADMIN);
    private final User normal = new User("Normal User", "user@example.com", "+61412345679",
        "U1", "user", "hash", Role.USER);

    private UserManager users;
    private int refreshCount;
    private DeleteUserTab tab;
    private FakeDialogs dialogs;

    @BeforeEach
    void setUp() {
        users = new UserManager();
        users.addUser(admin);
        users.addUser(normal);
        refreshCount = 0;
        tab = new DeleteUserTab(
            new AdminUserService(users, FAKE_HASHER),
            () -> admin,
            () -> refreshCount++
        );
        dialogs = new FakeDialogs();
        tab.setDialogs(dialogs);
    }

    // B3: deleting a valid user removes them, clears the field and refreshes the Users tab
    @Test
    void validIdDeletesUserClearsFieldAndRefreshes() {
        tab.idField.setText("U1");

        String message = tab.delete("U1");

        assertTrue(message.startsWith("Deleted user"));
        assertTrue(users.findById("U1").isEmpty());
        assertEquals("", tab.idField.getText());
        assertEquals(1, refreshCount);
    }

    // B3: trying to delete yourself shows the reason and keeps the user
    @Test
    void deletingSelfShowsError() {
        String message = tab.delete("A1");

        assertTrue(message.contains(AdminUserService.CANNOT_DELETE_SELF_MESSAGE));
        assertTrue(users.findById("A1").isPresent());
        assertEquals(0, refreshCount);
    }

    // B3: an unknown ID shows an error
    @Test
    void unknownIdShowsError() {
        String message = tab.delete("NOPE");

        assertTrue(message.startsWith("Could not delete user"));
        assertEquals(0, refreshCount);
    }

    // B3: the tab has a panel to add to the Admin Panel
    @Test
    void hasPanel() {
        assertNotNull(tab.getPanel());
    }

    // B3: an empty ID is rejected before asking "Are you sure?"
    @Test
    void emptyIdAsksForAnId() {
        tab.idField.setText("   ");

        tab.confirmAndDelete();

        assertEquals("Please enter a user ID.", tab.getStatus());
        assertTrue(dialogs.confirmations.isEmpty());
    }

    // B3: answering Yes deletes the user
    @Test
    void confirmingDeletesTheUser() {
        tab.idField.setText("U1");

        tab.confirmAndDelete();

        assertTrue(users.findById("U1").isEmpty());
        assertTrue(tab.getStatus().startsWith("Deleted user"));
        assertEquals(1, refreshCount);
    }

    // B3: answering No keeps the user
    @Test
    void decliningKeepsTheUser() {
        dialogs.confirmAnswer = false;
        tab.idField.setText("U1");

        tab.confirmAndDelete();

        assertTrue(users.findById("U1").isPresent());
        assertEquals(0, refreshCount);
        assertFalse(dialogs.confirmations.get(0).contains("scroll"));
    }

    // B3: the confirmation warns how many scrolls will also be deleted
    @Test
    void confirmationWarnsAboutOwnedScrolls() {
        ScrollManager scrolls = new ScrollManager();
        scrolls.addScroll(new Scroll("S1", "Fireball", "U1",
            LocalDate.of(2026, 10, 12), Path.of("S1.txt")));
        scrolls.addScroll(new Scroll("S2", "Ice Lance", "U1",
            LocalDate.of(2026, 10, 12), Path.of("S2.txt")));
        DeleteUserTab tabWithScrolls = new DeleteUserTab(
            new AdminUserService(users, FAKE_HASHER, scrolls),
            () -> admin,
            () -> refreshCount++
        );
        tabWithScrolls.setDialogs(dialogs);
        dialogs.confirmAnswer = false;   // say No, so nothing is deleted
        tabWithScrolls.idField.setText("U1");

        tabWithScrolls.confirmAndDelete();

        assertTrue(dialogs.confirmations.get(0).contains("Their 2 scrolls will also be deleted."));
        assertTrue(users.findById("U1").isPresent());
    }
}