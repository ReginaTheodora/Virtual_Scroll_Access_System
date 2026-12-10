package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vsas.Role;
import vsas.Scroll;
import vsas.ScrollDeleteService;
import vsas.ScrollManager;
import vsas.User;

/** C3: the Delete button flow, using fake dialogs so nothing pops up or blocks. */
class ViewScrollsScreenDeleteTest {

    private static final User ALICE = new User("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h", Role.USER);
    private static final User BOB = new User("Bob Jones", "bob@email.com", "+61412345679", "U2", "bob", "h", Role.USER);

    /** Answers instantly with pre-set replies and records what was shown. */
    private static class FakeDialogs implements Dialogs {
        String typedId;
        boolean confirmAnswer = true;
        final List<String> confirmations = new ArrayList<>();
        final List<String> messages = new ArrayList<>();

        @Override
        public String askText(Component parent, String message) {
            return typedId;
        }

        @Override
        public boolean confirm(Component parent, String message) {
            confirmations.add(message);
            return confirmAnswer;
        }

        @Override
        public void showMessage(Component parent, String message) {
            messages.add(message);
        }
    }

    @TempDir
    Path tempDir;

    private ScrollManager scrolls;
    private Scroll fireball;
    private FakeDialogs dialogs;
    private User currentUser;
    private ViewScrollsScreen screen;

    @BeforeEach
    void setUp() throws IOException {
        scrolls = new ScrollManager();
        Path stored = Files.writeString(tempDir.resolve("S1.txt"), "Ignis!");
        fireball = new Scroll("S1", "Fireball", "U1", LocalDate.of(2026, 10, 12), stored);
        scrolls.addScroll(fireball);

        dialogs = new FakeDialogs();
        currentUser = ALICE;
        screen = new ViewScrollsScreen(new Navigator(new MainFrame()), scrolls);
        screen.setUploadService(null, () -> currentUser);
        screen.setDeleteService(new ScrollDeleteService(scrolls));
        screen.setDialogs(dialogs);
        screen.onShow();
    }

    @Test
    void ownerDeletesAfterConfirmingAndListRefreshes() {
        dialogs.typedId = "S1";

        screen.deleteScroll();

        assertEquals(List.of("Delete 'Fireball' (S1)? This cannot be undone."), dialogs.confirmations);
        assertEquals(List.of("Deleted scroll: Fireball"), dialogs.messages);
        assertTrue(scrolls.getScrolls().isEmpty());
        assertFalse(Files.exists(fireball.getStoredFile()));
        assertEquals("No scrolls available.", screen.getDisplayedScrolls());
    }

    @Test
    void answeringNoKeepsTheScroll() {
        dialogs.typedId = "S1";
        dialogs.confirmAnswer = false;

        screen.deleteScroll();

        assertEquals(1, scrolls.getScrolls().size());
        assertTrue(Files.exists(fireball.getStoredFile()));
        assertTrue(dialogs.messages.isEmpty());
    }

    @Test
    void cancellingThePromptDoesNothing() {
        dialogs.typedId = null;

        screen.deleteScroll();

        assertEquals(1, scrolls.getScrolls().size());
        assertTrue(dialogs.confirmations.isEmpty());
        assertTrue(dialogs.messages.isEmpty());
    }

    @Test
    void unknownIdShowsClearMessageWithoutAskingToConfirm() {
        dialogs.typedId = "S9";

        screen.deleteScroll();

        assertTrue(dialogs.confirmations.isEmpty());
        assertEquals(List.of("Failed to delete scroll: No scroll found with ID: S9"), dialogs.messages);
        assertEquals(1, scrolls.getScrolls().size());
    }

    @Test
    void otherUsersScrollCannotBeDeleted() {
        currentUser = BOB;
        dialogs.typedId = "S1";

        screen.deleteScroll();

        assertTrue(dialogs.confirmations.isEmpty());
        assertEquals(List.of("Failed to delete scroll: " + ScrollDeleteService.NOT_OWNER_MESSAGE), dialogs.messages);
        assertEquals(1, scrolls.getScrolls().size());
    }

    @Test
    void guestIsToldNoBeforeBeingAskedForAnId() {
        currentUser = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);
        dialogs.typedId = "S1";

        screen.deleteScroll();

        assertEquals(List.of(ScrollDeleteService.GUEST_MESSAGE), dialogs.messages);
        assertEquals(1, scrolls.getScrolls().size());
    }

    @Test
    void deleteButtonIsDisabledForGuestsAndEnabledForUsers() {
        assertTrue(screen.isDeleteEnabled());

        currentUser = null;
        screen.onShow();

        assertFalse(screen.isDeleteEnabled());
    }

    @Test
    void missingDeleteServiceShowsMessage() {
        ViewScrollsScreen unwired = new ViewScrollsScreen(new Navigator(new MainFrame()), scrolls);
        unwired.setUploadService(null, () -> ALICE);
        unwired.setDialogs(dialogs);

        unwired.deleteScroll();

        assertEquals(List.of("Delete service is not available."), dialogs.messages);
        assertEquals(1, scrolls.getScrolls().size());
    }

    @Test
    void fileDeleteFailureShowsMessageAndKeepsScroll() throws IOException {
        Path folder = Files.createDirectory(tempDir.resolve("S2.txt"));
        Files.writeString(folder.resolve("inside.txt"), "x");   // a non-empty folder can't be deleted
        scrolls.addScroll(new Scroll("S2", "Ice Wall", "U1", LocalDate.of(2026, 10, 12), folder));
        dialogs.typedId = "S2";

        screen.deleteScroll();

        assertEquals(1, dialogs.messages.size());
        assertTrue(dialogs.messages.get(0).startsWith("Failed to delete scroll: "));
        assertTrue(scrolls.isIdTaken("S2"));
    }
}
