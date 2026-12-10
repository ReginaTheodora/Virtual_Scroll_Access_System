package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vsas.Role;
import vsas.Scroll;
import vsas.ScrollDownloadService;
import vsas.ScrollEditService;
import vsas.ScrollManager;
import vsas.User;

/**
 * Tests for the ViewScrollsScreen methods that work without pop-ups
 * (IMP-13 validation, IMP-10 edit checks and replace file, IMP-11 download).
 */
class ViewScrollsScreenLogicTest {

    @TempDir
    Path tempDir;

    private final User owner = new User("Owner One", "owner@example.com", "+61412345678",
        "U1", "owner", "hash", Role.USER);
    private final User other = new User("Other Two", "other@example.com", "+61412345679",
        "U2", "other", "hash", Role.USER);
    private final User guest = new User("Guest", "guest@example.com", "+61412345670",
        "G1", "guest", "hash", Role.GUEST);

    private ScrollManager scrolls;
    private Path storedFile;

    @BeforeEach
    void setUp() throws IOException {
        scrolls = new ScrollManager();
        storedFile = tempDir.resolve("S1.txt");
        Files.writeString(storedFile, "old content");
        scrolls.addScroll(new Scroll("S1", "Fireball", "U1",
            LocalDate.of(2026, 10, 12), storedFile));
    }

    private ViewScrollsScreen screenFor(User user) {
        ViewScrollsScreen screen =
            new ViewScrollsScreen(new Navigator(new MainFrame()), scrolls);
        screen.setUploadService(null, () -> user);
        return screen;
    }

    // ---------- IMP-13: validation before choosing a file ----------

    @Test
    void validateScrollIdRejectsBlankAndExistingIds() {
        ViewScrollsScreen screen = screenFor(owner);

        assertThrows(IllegalArgumentException.class, () -> screen.validateScrollId(" "));
        assertThrows(IllegalArgumentException.class, () -> screen.validateScrollId(null));
        assertThrows(IllegalArgumentException.class, () -> screen.validateScrollId("S1"));
    }

    @Test
    void validateScrollIdAcceptsNewId() {
        assertDoesNotThrow(() -> screenFor(owner).validateScrollId("S2"));
    }

    @Test
    void validateScrollNameRejectsBlankAndExistingNames() {
        ViewScrollsScreen screen = screenFor(owner);

        assertThrows(IllegalArgumentException.class, () -> screen.validateScrollName(" "));
        assertThrows(IllegalArgumentException.class, () -> screen.validateScrollName(null));
        assertThrows(IllegalArgumentException.class, () -> screen.validateScrollName(" fireball "));
    }

    @Test
    void validateScrollNameAcceptsNewName() {
        assertDoesNotThrow(() -> screenFor(owner).validateScrollName("Ice Wall"));
    }

    // ---------- IMP-10: edit checks ----------

    @Test
    void checkCanEditWithoutServiceShowsMessage() {
        assertEquals("Edit service is not available.", screenFor(owner).checkCanEdit("S1"));
    }

    @Test
    void ownerCanEditButOthersAndUnknownIdsCannot() {
        ViewScrollsScreen ownerScreen = screenFor(owner);
        ownerScreen.setEditService(new ScrollEditService(scrolls));
        ViewScrollsScreen otherScreen = screenFor(other);
        otherScreen.setEditService(new ScrollEditService(scrolls));

        assertNull(ownerScreen.checkCanEdit("S1"));
        assertTrue(otherScreen.checkCanEdit("S1").startsWith("Failed to edit scroll"));
        assertTrue(ownerScreen.checkCanEdit("NOPE").startsWith("Failed to edit scroll"));
    }

    // ---------- IMP-10: replace file ----------

    @Test
    void applyReplaceFileWithoutServiceShowsMessage() {
        assertEquals("Edit service is not available.",
            screenFor(owner).applyReplaceFile("S1", storedFile));
    }

    @Test
    void ownerCanReplaceFileFromScreen() throws IOException {
        ViewScrollsScreen screen = screenFor(owner);
        screen.setEditService(new ScrollEditService(scrolls));
        Path newFile = tempDir.resolve("upload").resolve("new.txt");
        Files.createDirectories(newFile.getParent());
        Files.writeString(newFile, "new content");

        String message = screen.applyReplaceFile("S1", newFile);

        assertTrue(message.startsWith("Scroll file replaced"));
        assertEquals("new content", Files.readString(storedFile));
    }

    @Test
    void otherUserCannotReplaceFileFromScreen() throws IOException {
        ViewScrollsScreen screen = screenFor(other);
        screen.setEditService(new ScrollEditService(scrolls));

        String message = screen.applyReplaceFile("S1", storedFile);

        assertTrue(message.startsWith("Failed to edit scroll"));
        assertEquals("old content", Files.readString(storedFile));
    }

    @Test
    void missingNewFileShowsErrorFromScreen() {
        ViewScrollsScreen screen = screenFor(owner);
        screen.setEditService(new ScrollEditService(scrolls));

        String message = screen.applyReplaceFile("S1", tempDir.resolve("missing.txt"));

        assertTrue(message.startsWith("Failed to edit scroll"));
    }

    // ---------- IMP-11: download with replace / keep both ----------

    @Test
    void guestCannotDownloadWithReplaceOption() {
        ViewScrollsScreen screen = screenFor(guest);
        screen.setDownloadService(new ScrollDownloadService());

        assertThrows(IllegalStateException.class,
            () -> screen.performDownload("S1", tempDir.resolve("out.txt"), true));
    }

    @Test
    void downloadWithReplaceOptionNeedsService() {
        assertThrows(IllegalStateException.class,
            () -> screenFor(owner).performDownload("S1", tempDir.resolve("out.txt"), true));
    }

    @Test
    void downloadWithReplaceOptionRejectsUnknownScroll() {
        ViewScrollsScreen screen = screenFor(owner);
        screen.setDownloadService(new ScrollDownloadService());

        assertThrows(IllegalArgumentException.class,
            () -> screen.performDownload("NOPE", tempDir.resolve("out.txt"), true));
    }

    @Test
    void downloadWithReplaceOptionSavesFile() throws IOException {
        ViewScrollsScreen screen = screenFor(other);
        screen.setDownloadService(new ScrollDownloadService());
        Path destination = tempDir.resolve("out.txt");

        screen.performDownload("S1", destination, true);

        assertEquals("old content", Files.readString(destination));
    }
}