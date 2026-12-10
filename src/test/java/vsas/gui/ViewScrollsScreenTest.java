
package vsas.gui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import javax.swing.JButton;
import javax.swing.JPanel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vsas.Role;
import vsas.Scroll;
import vsas.ScrollDownloadService;
import vsas.ScrollEditService;
import vsas.ScrollManager;
import vsas.User;

public class ViewScrollsScreenTest {

    @Test
    void shouldShowEmptyMessage() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = new ScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.onShow();

        assertEquals(
                "No scrolls available.",
                screen.getDisplayedScrolls()
        );
    }

    @Test
    void shouldShowAvailableScrolls() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = createScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.onShow();

        String displayed = screen.getDisplayedScrolls();

        assertTrue(displayed.contains("S001"));
        assertTrue(displayed.contains("Ancient History"));
        assertTrue(displayed.contains("S002"));
        assertTrue(displayed.contains("Greek Philosophy"));
        assertTrue(displayed.contains("U001"));
        assertTrue(displayed.contains("2026-10-14"));
    }

    @Test
    void shouldHaveCorrectScreenId() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = new ScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        assertEquals("view-scrolls", screen.getId());
        assertNotNull(screen.getPanel());
    }

    @Test
    void shouldRefreshWhenNewScrollIsAdded() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = new ScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.onShow();

        assertEquals(
                "No scrolls available.",
                screen.getDisplayedScrolls()
        );

        manager.addScroll(new Scroll(
                "S003",
                "New Scroll",
                "U001",
                LocalDate.of(2026, 10, 14),
                Path.of("new.pdf")
        ));

        screen.onShow();

        assertTrue(
                screen.getDisplayedScrolls().contains("New Scroll")
        );
    }

    @Test
    void backButtonShouldReturnToWelcomeScreen() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        ViewScrollsScreen screen =
                new ViewScrollsScreen(
                        navigator,
                        new ScrollManager()
                );

        navigator.registerScreen(
                new WelcomeScreen(navigator, () -> {})
        );

        navigator.registerScreen(screen);

        navigator.showScreen(ViewScrollsScreen.ID);

        JPanel buttonPanel =
                (JPanel) screen.getPanel().getComponent(2);

        // A4: Back is at index 2.
        JButton backButton =
                (JButton) buttonPanel.getComponent(2);

        assertEquals("Back", backButton.getText());

        backButton.doClick();

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void uploadButtonShouldHandleNoLoggedInUser() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        ViewScrollsScreen screen =
                new ViewScrollsScreen(
                        navigator,
                        new ScrollManager()
                );

        JPanel buttonPanel =
                (JPanel) screen.getPanel().getComponent(2);

        JButton uploadButton =
                (JButton) buttonPanel.getComponent(0);

        assertEquals("Upload Scroll", uploadButton.getText());
        assertNotNull(uploadButton);

        // A6: Guest upload is disabled.
        assertFalse(uploadButton.isEnabled());
    }

    @Test
    void shouldHaveUploadButton() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = new ScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.onShow();

        JPanel buttonPanel =
                (JPanel) screen.getPanel().getComponent(2);

        JButton uploadButton =
                (JButton) buttonPanel.getComponent(0);

        assertEquals("Upload Scroll", uploadButton.getText());

        // A6: No authenticated user means Guest.
        assertFalse(uploadButton.isEnabled());
    }

    @Test
    void shouldHaveUploadProfileBackAndEditButtons() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(
                        navigator,
                        new ScrollManager()
                );

        JPanel buttonPanel =
                (JPanel) screen.getPanel().getComponent(2);

        // A4 + A6 + C2: Upload, My Profile, Back, Edit
        // A4 + A6 +  A7: Upload, My Profile, Back, Logout
        // B4: Seven existing buttons plus View Statistics
        // D4: Add one Preview Scroll button
        assertEquals(9, buttonPanel.getComponentCount());

        assertEquals(
                "Upload Scroll",
                ((JButton) buttonPanel.getComponent(0)).getText()
        );

        assertEquals(
                "My Profile",
                ((JButton) buttonPanel.getComponent(1)).getText()
        );

        assertEquals(
                "Back",
                ((JButton) buttonPanel.getComponent(2)).getText()
        );

        assertEquals(
                "Logout",
                ((JButton) buttonPanel.getComponent(3)).getText()
        );

        assertEquals(
                "Download Scroll",
                ((JButton) buttonPanel.getComponent(4)).getText()
        );

        // D4: Preview Scroll
        assertEquals(
                "Preview Scroll",
                ((JButton) buttonPanel.getComponent(5)).getText()
        );

        assertEquals(
                "Edit Scroll",
                ((JButton) buttonPanel.getComponent(6)).getText()
        );

        assertEquals(
        "Delete Scroll",
                ((JButton) buttonPanel.getComponent(7)).getText()
        );

        // B4: Verify the statistics button.
        JButton statisticsButton =
                (JButton) buttonPanel.getComponent(8);

        assertEquals("View Statistics", statisticsButton.getText());

        // Guest should not see the statistics button.
        assertFalse(statisticsButton.isVisible());
    }


    @Test
    void guestRoleShouldHaveRestrictedAccess() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(
                        navigator,
                        new ScrollManager()
                );

        // Create a user with an explicit GUEST role
        User guest = new User(
                "Guest",
                "guest@example.com",
                "+61412345678",
                "G001",
                "guest",
                null,
                Role.GUEST
        );

        screen.setUploadService(null, () -> guest);
        screen.onShow();

        // Guest cannot upload
        assertFalse(screen.isUploadEnabled());

        JPanel buttonPanel =
                (JPanel) screen.getPanel().getComponent(2);

        JButton backButton =
                (JButton) buttonPanel.getComponent(2);

        JButton logoutButton =
                (JButton) buttonPanel.getComponent(3);

        // Guest can go Back but cannot Logout
        assertTrue(backButton.isVisible());
        assertFalse(logoutButton.isVisible());
    }


    @Test
    void guestCannotOpenProfile() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(
                        navigator,
                        new ScrollManager()
                );

        screen.onShow();

        JPanel buttonPanel =
                (JPanel) screen.getPanel().getComponent(2);

        JButton profileButton =
                (JButton) buttonPanel.getComponent(1);

        assertEquals("My Profile", profileButton.getText());
        assertFalse(profileButton.isEnabled());
    }

    @Test
    void shouldDisplayMultipleScrollsInOrder() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = new ScrollManager();

        manager.addScroll(new Scroll(
                "S101",
                "First Scroll",
                "U101",
                LocalDate.of(2026, 10, 15),
                Path.of("first.pdf")
        ));

        manager.addScroll(new Scroll(
                "S102",
                "Second Scroll",
                "U102",
                LocalDate.of(2026, 10, 15),
                Path.of("second.pdf")
        ));

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.onShow();

        String displayed = screen.getDisplayedScrolls();

        assertTrue(
                displayed.indexOf("First Scroll")
                        < displayed.indexOf("Second Scroll")
        );
    }

    // A6: Guest search tests

    @Test
    void guestCanSearchScrollById() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = createScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.setFilters("S001", "", "", "");

        String displayed = screen.getDisplayedScrolls();

        assertTrue(displayed.contains("Ancient History"));
        assertFalse(displayed.contains("Greek Philosophy"));
    }

    @Test
    void guestCanSearchScrollByName() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = createScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.setFilters("", "", "greek", "");

        String displayed = screen.getDisplayedScrolls();

        assertTrue(displayed.contains("Greek Philosophy"));
        assertFalse(displayed.contains("Ancient History"));
    }

    @Test
    void guestSearchShowsMessageWhenNoResults() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = createScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.setFilters("", "", "Nonexistent", "");

        assertEquals(
                "No matching scrolls found. "
                        + "Please check your search criteria and try again.",
                screen.getDisplayedScrolls()
        );
    }

    @Test
    void guestCannotUploadScroll() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(
                        navigator,
                        new ScrollManager()
                );

        screen.onShow();

        assertFalse(screen.isUploadEnabled());
    }

    @Test
    void guestCanClearSearchAndViewAllScrolls() {
        Navigator navigator = new Navigator(new MainFrame());
        ScrollManager manager = createScrollManager();

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, manager);

        screen.setFilters("S001", "", "", "");

        assertFalse(
                screen.getDisplayedScrolls()
                        .contains("Greek Philosophy")
        );

        // D3: Clear restores all scrolls.
        screen.clearFilters();

        String displayed = screen.getDisplayedScrolls();

        assertTrue(displayed.contains("Ancient History"));
        assertTrue(displayed.contains("Greek Philosophy"));
    }

    // =========================
    // C2: Edit Own Scroll Tests
    // =========================

    // Owns S001 in createScrollManager()
    private final User owner = new User("Owner One", "owner@example.com",
            "+61412345678", "U001", "owner", "hash", Role.USER);

    // Sets up a screen with the edit service and a logged-in user
    private ViewScrollsScreen screenLoggedInAs(User user, ScrollManager manager) {
        ViewScrollsScreen screen =
                new ViewScrollsScreen(new Navigator(new MainFrame()), manager);

        screen.setEditService(new ScrollEditService(manager));
        // No upload service needed here; this just sets the logged-in user
        screen.setUploadService(null, () -> user);
        screen.onShow();
        return screen;
    }

    @Test
    void guestCannotEditScroll() {
        ViewScrollsScreen screen =
                new ViewScrollsScreen(new Navigator(new MainFrame()), new ScrollManager());

        screen.onShow();

        assertFalse(screen.isEditEnabled());
    }

    @Test
    void loggedInUserCanUseEditButton() {
        ViewScrollsScreen screen = screenLoggedInAs(owner, createScrollManager());

        assertTrue(screen.isEditEnabled());
    }

    @Test
    void ownerCanEditOwnScrollFromScreen() {
        ViewScrollsScreen screen = screenLoggedInAs(owner, createScrollManager());

        String message = screen.applyEdit("S001", "Modern History");

        assertEquals("Scroll updated: Modern History", message);
        assertTrue(screen.getDisplayedScrolls().contains("Modern History"));
        assertFalse(screen.getDisplayedScrolls().contains("Ancient History"));
    }

    @Test
    void userCannotEditOtherUsersScrollFromScreen() {
        ViewScrollsScreen screen = screenLoggedInAs(owner, createScrollManager());

        // S002 belongs to U002, not the owner
        String message = screen.applyEdit("S002", "Hacked");

        assertTrue(message.contains(ScrollEditService.NOT_OWNER_MESSAGE));
        assertTrue(screen.getDisplayedScrolls().contains("Greek Philosophy"));
    }

    @Test
    void invalidEditShowsErrorMessage() {
        ViewScrollsScreen screen = screenLoggedInAs(owner, createScrollManager());

        assertTrue(screen.applyEdit("S999", "Ghost").startsWith("Failed to edit scroll"));
        assertTrue(screen.applyEdit("S001", "  ").startsWith("Failed to edit scroll"));
    }

    @Test
    void editWithoutServiceShowsMessage() {
        ViewScrollsScreen screen =
                new ViewScrollsScreen(new Navigator(new MainFrame()), createScrollManager());

        assertEquals("Edit service is not available.", screen.applyEdit("S001", "Name"));
    }

    // Test data helper
    private ScrollManager createScrollManager() {
        ScrollManager manager = new ScrollManager();

        manager.addScroll(new Scroll(
                "S001",
                "Ancient History",
                "U001",
                LocalDate.of(2026, 10, 14),
                Path.of("history.pdf")
        ));

        manager.addScroll(new Scroll(
                "S002",
                "Greek Philosophy",
                "U002",
                LocalDate.of(2026, 10, 14),
                Path.of("philosophy.pdf")
        ));

        return manager;
    }

    // =========================
    // D2: Guest Download Restriction
    // =========================

    @Test
    void guestCannotDownloadScroll() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, new ScrollManager());

        screen.onShow();

        assertFalse(screen.isDownloadEnabled());
    }

    // =========================
    // D2: Logged-in User Download Access
    // =========================

    @Test
    void loggedInUserCanAccessDownloadButton() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, new ScrollManager());

        User user = new User(
                "Test User",
                "test@example.com",
                "+61412345678",
                "U001",
                "testuser",
                "hashedPassword",
                Role.USER
        );

        screen.setUploadService(null, () -> user);
        screen.onShow();

        assertTrue(screen.isDownloadEnabled());
    }


    // =========================
    // D2: Scroll Lookup
    // =========================

    @Test
    void downloadLookupShouldFindCorrectScroll() {
        ScrollManager manager = new ScrollManager();

        Scroll scroll = new Scroll(
                "S001",
                "Lecture Notes",
                "U001",
                LocalDate.now(),
                Path.of("data/scrolls/S001.txt")
        );

        manager.addScroll(scroll);

        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                manager
        );

        assertSame(scroll, screen.findScrollById("S001"));
        assertSame(scroll, screen.findScrollById("s001"));
        assertSame(scroll, screen.findScrollById(" S001 "));
    }

    @Test
    void downloadLookupShouldRejectUnknownOrBlankId() {
        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                new ScrollManager()
        );

        assertNull(screen.findScrollById("UNKNOWN"));
        assertNull(screen.findScrollById(""));
        assertNull(screen.findScrollById("   "));
        assertNull(screen.findScrollById(null));
    }


    // =========================
    // D2: Download Integration
    // =========================

    @Test
    void downloadShouldSaveCorrectFile(@TempDir Path tempDir)
            throws IOException {

        Path source = tempDir.resolve("S001.txt");
        Files.writeString(source, "Hello VSAS!");

        ScrollManager manager = new ScrollManager();
        manager.addScroll(new Scroll(
                "S001",
                "Lecture Notes",
                "U001",
                LocalDate.now(),
                source
        ));

        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                manager
        );

        User user = new User(
                "Test User",
                "test@example.com",
                "+61412345678",
                "U001",
                "testuser",
                "hashedPassword",
                Role.USER
        );

        screen.setUploadService(null, () -> user);
        screen.setDownloadService(new ScrollDownloadService());

        Path destination = tempDir.resolve("downloaded.txt");

        screen.performDownload("S001", destination);

        assertEquals(
                "Hello VSAS!",
                Files.readString(destination)
        );
    }


    // =========================
    // D2: Download Error Handling
    // =========================

    @Test
    void guestCannotPerformDownload(@TempDir Path tempDir) {
        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                new ScrollManager()
        );

        screen.setDownloadService(new ScrollDownloadService());

        assertThrows(
                IllegalStateException.class,
                () -> screen.performDownload(
                        "S001",
                        tempDir.resolve("download.txt")
                )
        );
    }

    @Test
    void downloadShouldRejectMissingScroll(@TempDir Path tempDir) {
        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                new ScrollManager()
        );

        User user = new User(
                "Test User",
                "test@example.com",
                "+61412345678",
                "U001",
                "testuser",
                "hashedPassword",
                Role.USER
        );

        screen.setUploadService(null, () -> user);
        screen.setDownloadService(new ScrollDownloadService());

        assertThrows(
                IllegalArgumentException.class,
                () -> screen.performDownload(
                        "UNKNOWN",
                        tempDir.resolve("download.txt")
                )
        );
    }

    @Test
    void downloadShouldRejectMissingService(@TempDir Path tempDir) {
        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                new ScrollManager()
        );

        User user = new User(
                "Test User",
                "test@example.com",
                "+61412345678",
                "U001",
                "testuser",
                "hashedPassword",
                Role.USER
        );

        screen.setUploadService(null, () -> user);

        assertThrows(
                IllegalStateException.class,
                () -> screen.performDownload(
                        "S001",
                        tempDir.resolve("download.txt")
                )
        );
    }

    // =========================
    // IMP-11: Cross-User Download
    // =========================

    @Test
    void anotherUserCanDownloadScrollThroughScreen(@TempDir Path tempDir)
            throws IOException {

        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Shared lecture notes");

        ScrollManager manager = new ScrollManager();

        Scroll scroll = new Scroll(
                "S001",
                "Lecture Notes",
                "U001",
                LocalDate.now(),
                source
        );

        manager.addScroll(scroll);

        // U002 downloads a scroll uploaded by U001.
        User downloader = new User(
                "Bella Smith",
                "bella@example.com",
                "+61498765432",
                "U002",
                "bella",
                "hashedPassword",
                Role.USER
        );

        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                manager
        );

        screen.setUploadService(null, () -> downloader);
        screen.setDownloadService(new ScrollDownloadService());

        Path destination = tempDir.resolve("downloaded.txt");

        screen.performDownload("S001", destination, false);

        assertTrue(Files.exists(destination));
        assertEquals(Files.readString(source), Files.readString(destination));
        assertEquals(1, scroll.getDownloadCount());
    }

    // =========================
    // IMP-11: Guest Restriction
    // =========================

    @Test
    void guestCannotDownloadThroughNewMethod(@TempDir Path tempDir) {
        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                new ScrollManager()
        );

        screen.setDownloadService(new ScrollDownloadService());

        Path destination = tempDir.resolve("downloaded.txt");

        assertThrows(
                IllegalStateException.class,
                () -> screen.performDownload("S001", destination, false)
        );

        assertFalse(Files.exists(destination));
    }

    // =========================
    // IMP-9: Guest Download Restriction Message
    // =========================

    @Test
    void guestSeesDownloadRestrictionMessage() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, new ScrollManager());

        screen.onShow();

        assertTrue(screen.isGuestNoticeVisible());
        assertEquals(
                ViewScrollsScreen.GUEST_DOWNLOAD_NOTICE,
                screen.getDownloadTooltip()
        );
        assertFalse(screen.isDownloadEnabled());
    }

    @Test
    void loggedInUserDoesNotSeeDownloadRestrictionMessage() {
        Navigator navigator = new Navigator(new MainFrame());

        ViewScrollsScreen screen =
                new ViewScrollsScreen(navigator, new ScrollManager());

        User user = new User(
                "Test User",
                "test@example.com",
                "+61412345678",
                "U001",
                "testuser",
                "hashedPassword",
                Role.USER
        );

        screen.setUploadService(null, () -> user);
        screen.onShow();

        assertFalse(screen.isGuestNoticeVisible());
        assertNull(screen.getDownloadTooltip());
        assertTrue(screen.isDownloadEnabled());
    }

    // D4: Guests can preview scroll content.
    @Test
    void guestCanPreviewScroll(@TempDir Path tempDir)
            throws IOException {

        Path source = tempDir.resolve("notes.txt");
        Files.writeString(source, "Hello VSAS!");

        ScrollManager manager = new ScrollManager();
        Scroll scroll = new Scroll(
                "S001", "Lecture Notes", "U001",
                LocalDate.now(), source
        );
        manager.addScroll(scroll);

        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()), manager
        );

        // No logged-in user: guest access.
        String content = screen.performPreview("S001");

        assertEquals("Hello VSAS!", content);
        assertEquals(0, scroll.getDownloadCount());
        assertEquals("Hello VSAS!", Files.readString(source));
    }

    // D4: Logged-in users can preview other users' scrolls.
    @Test
    void loggedInUserCanPreviewAnotherUsersScroll(@TempDir Path tempDir)
            throws IOException {

        Path source = tempDir.resolve("shared.md");
        Files.writeString(source, "Shared study notes");

        ScrollManager manager = new ScrollManager();
        Scroll scroll = new Scroll(
                "S002", "Shared Notes", "U001",
                LocalDate.now(), source
        );
        manager.addScroll(scroll);

        User downloader = new User(
                "Bella Smith",
                "bella@example.com",
                "+61498765432",
                "U002",
                "bella",
                "hashedPassword",
                Role.USER
        );

        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()), manager
        );

        screen.setUploadService(null, () -> downloader);

        assertEquals(
                "Shared study notes",
                screen.performPreview("S002")
        );

        assertEquals(0, scroll.getDownloadCount());
    }

    // D4: Unknown scroll IDs are rejected.
    @Test
    void previewShouldRejectUnknownScrollId() {

        ViewScrollsScreen screen = new ViewScrollsScreen(
                new Navigator(new MainFrame()),
                new ScrollManager()
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> screen.performPreview("UNKNOWN")
        );

        assertEquals("Scroll not found.", exception.getMessage());
    }
}