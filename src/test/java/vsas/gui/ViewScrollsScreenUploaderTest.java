package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vsas.Scroll;
import vsas.ScrollManager;
import vsas.User;
import vsas.UserManager;

/** IMP-7: uploaders are shown by username, while IDs still drive filtering. */
class ViewScrollsScreenUploaderTest {

    private UserManager users;
    private ScrollManager scrolls;
    private ViewScrollsScreen screen;

    @BeforeEach
    void setUp() {
        users = new UserManager();
        users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");
        users.registerUser("Alice Brown", "brown@email.com", "+61412345679", "U2", "alice", "h");   // same username

        scrolls = new ScrollManager();
        scrolls.addScroll(new Scroll("S1", "Fireball", "U1", LocalDate.of(2026, 10, 12), Path.of("S1.txt")));
        scrolls.addScroll(new Scroll("S2", "Ice Lance", "U2", LocalDate.of(2026, 10, 12), Path.of("S2.txt")));
        scrolls.addScroll(new Scroll("S3", "Old Spell", "GONE", LocalDate.of(2026, 10, 12), Path.of("S3.txt")));

        screen = new ViewScrollsScreen(new Navigator(new MainFrame()), scrolls);
        screen.setUploaderNames(id -> users.findById(id).map(User::getUsername).orElse(null));
        screen.onShow();
    }

    @Test
    void showsUsernameWithIdInTheList() {
        String displayed = screen.getDisplayedScrolls();

        assertTrue(displayed.contains("Uploaded by: alice (U1)"), displayed);
    }

    @Test
    void sameUsernameIsToldApartByTheId() {
        String displayed = screen.getDisplayedScrolls();

        assertTrue(displayed.contains("Uploaded by: alice (U1)"));
        assertTrue(displayed.contains("Uploaded by: alice (U2)"));
    }

    @Test
    void fallsBackToTheIdWhenTheUserNoLongerExists() {
        assertTrue(screen.getDisplayedScrolls().contains("Uploaded by: GONE | "));
        assertEquals("GONE", screen.uploaderLabel("GONE"));
    }

    @Test
    void showsJustTheIdWhenNoLookupIsConnected() {
        ViewScrollsScreen plain = new ViewScrollsScreen(new Navigator(new MainFrame()), scrolls);
        plain.onShow();

        assertTrue(plain.getDisplayedScrolls().contains("Uploaded by: U1 | "));
    }

    @Test
    void blankUsernameAlsoFallsBackToTheId() {
        screen.setUploaderNames(id -> " ");

        assertEquals("U1", screen.uploaderLabel("U1"));
    }

    @Test
    void filteringStillUsesTheUploaderId() {
        screen.setFilters("", "U2", "", "");
        String byId = screen.getDisplayedScrolls();
        assertTrue(byId.contains("Ice Lance"));
        assertFalse(byId.contains("Fireball"));

        screen.setFilters("", "alice", "", "");   // usernames aren't unique, so they don't filter
        assertTrue(screen.getDisplayedScrolls().startsWith("No matching scrolls found."));
    }

    @Test
    void lookupCannotBeNull() {
        assertThrows(NullPointerException.class, () -> screen.setUploaderNames(null));
    }
}
