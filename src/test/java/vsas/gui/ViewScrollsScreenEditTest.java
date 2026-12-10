package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import vsas.Role;
import vsas.Scroll;
import vsas.ScrollEditService;
import vsas.ScrollManager;
import vsas.User;

/** C2 + IMP-10: the Edit Scroll flow, using fake dialogs so nothing pops up. */
class ViewScrollsScreenEditTest {

    /** Answers instantly with pre-set replies and records what was shown. */
    private static class FakeDialogs implements Dialogs {
        final Deque<String> typed = new ArrayDeque<>();
        int option = 0;
        int optionsAsked = 0;
        Path file;
        final List<String> messages = new ArrayList<>();

        @Override
        public String askText(Component parent, String message) {
            return typed.poll();   // null when nothing left, like pressing Cancel
        }

        @Override
        public boolean confirm(Component parent, String message) {
            return true;
        }

        @Override
        public void showMessage(Component parent, String message) {
            messages.add(message);
        }

        @Override
        public int chooseOption(Component parent, String message, String[] options) {
            optionsAsked++;
            return option;
        }

        @Override
        public Path chooseFile(Component parent, String title) {
            return file;
        }
    }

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
    private FakeDialogs dialogs;

    @BeforeEach
    void setUp() throws IOException {
        scrolls = new ScrollManager();
        storedFile = tempDir.resolve("S1.txt");
        Files.writeString(storedFile, "old");
        scrolls.addScroll(new Scroll("S1", "Fireball", "U1",
            LocalDate.of(2026, 10, 12), storedFile));
        dialogs = new FakeDialogs();
    }

    private ViewScrollsScreen screenFor(User user, boolean withService) {
        ViewScrollsScreen screen =
            new ViewScrollsScreen(new Navigator(new MainFrame()), scrolls);
        screen.setUploadService(null, () -> user);
        if (withService) {
            screen.setEditService(new ScrollEditService(scrolls));
        }
        screen.setDialogs(dialogs);
        return screen;
    }

    private Path newFile(String content) throws IOException {
        Path file = Files.createDirectories(tempDir.resolve("upload")).resolve("new.txt");
        Files.writeString(file, content);
        return file;
    }

    @Test
    void guestIsToldNoBeforeBeingAskedAnything() {
        screenFor(guest, true).editScroll();

        assertEquals(List.of(ScrollEditService.GUEST_MESSAGE), dialogs.messages);
        assertEquals(0, dialogs.optionsAsked);
    }

    @Test
    void cancellingTheIdDoesNothing() {
        screenFor(owner, true).editScroll();

        assertTrue(dialogs.messages.isEmpty());
        assertEquals(0, dialogs.optionsAsked);
    }

    @Test
    void otherUsersScrollIsRejectedBeforeChoosing() {
        dialogs.typed.add("S1");

        screenFor(other, true).editScroll();

        assertTrue(dialogs.messages.get(0).startsWith("Failed to edit scroll"));
        assertEquals(0, dialogs.optionsAsked);
    }

    @Test
    void missingEditServiceShowsMessage() {
        dialogs.typed.add("S1");

        screenFor(owner, false).editScroll();

        assertEquals(List.of("Edit service is not available."), dialogs.messages);
    }

    @Test
    void ownerCanRenameThroughTheFlow() {
        dialogs.typed.add("S1");
        dialogs.typed.add("Greater Fireball");
        dialogs.option = 0;

        screenFor(owner, true).editScroll();

        assertEquals("Greater Fireball", scrolls.findById("S1").orElseThrow().getName());
        assertEquals(1, dialogs.messages.size());
    }

    @Test
    void cancellingTheNewNameKeepsTheOldName() {
        dialogs.typed.add("S1");
        dialogs.option = 0;

        screenFor(owner, true).editScroll();

        assertEquals("Fireball", scrolls.findById("S1").orElseThrow().getName());
        assertTrue(dialogs.messages.isEmpty());
    }

    @Test
    void ownerCanReplaceFileThroughTheFlow() throws IOException {
        dialogs.typed.add("S1");
        dialogs.option = 1;
        dialogs.file = newFile("new");

        screenFor(owner, true).editScroll();

        assertEquals("new", Files.readString(storedFile));
        assertTrue(dialogs.messages.get(0).startsWith("Scroll file replaced"));
    }

    @Test
    void cancellingTheFilePickerKeepsTheOldFile() throws IOException {
        dialogs.typed.add("S1");
        dialogs.option = 1;
        dialogs.file = null;

        screenFor(owner, true).editScroll();

        assertEquals("old", Files.readString(storedFile));
        assertTrue(dialogs.messages.isEmpty());
    }

    @Test
    void choosingCancelDoesNothing() throws IOException {
        dialogs.typed.add("S1");
        dialogs.option = 2;

        screenFor(owner, true).editScroll();

        assertEquals("Fireball", scrolls.findById("S1").orElseThrow().getName());
        assertEquals("old", Files.readString(storedFile));
        assertTrue(dialogs.messages.isEmpty());
    }
}