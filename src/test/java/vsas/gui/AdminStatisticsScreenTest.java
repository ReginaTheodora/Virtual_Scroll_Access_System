package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vsas.Role;
import vsas.Scroll;
import vsas.ScrollManager;
import vsas.ScrollStatisticsService;
import vsas.User;

class AdminStatisticsScreenTest {

    private final User admin = new User("Admin One", "admin@example.com", "+61412345678",
        "A1", "admin", "hash", Role.ADMIN);
    private final User normal = new User("Normal User", "user@example.com", "+61412345679",
        "U1", "user", "hash", Role.USER);

    private ScrollManager scrolls;

    @BeforeEach
    void setUp() {
        scrolls = new ScrollManager();
        scrolls.addScroll(new Scroll("S1", "Fireball", "U1",
            LocalDate.of(2026, 10, 1), Path.of("data/scrolls/S1.txt"), 2));
        scrolls.addScroll(new Scroll("S2", "Ice Wall", "U1",
            LocalDate.of(2026, 10, 2), Path.of("data/scrolls/S2.txt"), 3));
    }

    private AdminStatisticsScreen screenFor(User user) {
        return new AdminStatisticsScreen(
            new Navigator(new MainFrame()),
            new ScrollStatisticsService(scrolls),
            () -> user
        );
    }

    // B4: admins see one row per scroll with its uploads and downloads
    @Test
    void adminSeesStatisticsForEachScroll() {
        AdminStatisticsScreen screen = screenFor(admin);

        screen.onShow();

        assertEquals(2, screen.getDisplayedRowCount());
        assertEquals("S1", screen.getDisplayedValueAt(0, 0));
        assertEquals("Fireball", screen.getDisplayedValueAt(0, 1));
        assertEquals(1, screen.getDisplayedValueAt(0, 2));
        assertEquals(2, screen.getDisplayedValueAt(0, 3));
        assertEquals(3, screen.getDisplayedValueAt(1, 3));
    }

    // B4: the summary shows total uploads and downloads
    @Test
    void adminSeesTotals() {
        AdminStatisticsScreen screen = screenFor(admin);

        screen.onShow();

        assertTrue(screen.getSummaryText().contains("Total Uploads: 2"));
        assertTrue(screen.getSummaryText().contains("Total Downloads: 5"));
    }

    // B4: opening the screen again shows fresh data, not old rows
    @Test
    void refreshesEachTimeItIsShown() {
        AdminStatisticsScreen screen = screenFor(admin);
        screen.onShow();

        scrolls.findById("S1").orElseThrow().incrementDownloadCount();
        screen.onShow();

        assertEquals(2, screen.getDisplayedRowCount());
        assertTrue(screen.getSummaryText().contains("Total Downloads: 6"));
    }

    // B4: normal users cannot see statistics
    @Test
    void nonAdminCannotViewStatistics() {
        AdminStatisticsScreen screen = screenFor(normal);

        assertThrows(IllegalStateException.class, screen::onShow);
    }
}