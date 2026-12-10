package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.io.IOException;
import java.nio.file.Files;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScrollEditServiceTest {

    private ScrollManager manager;
    private ScrollEditService service;

    private final User owner = new User("Owner One", "owner@example.com", "+61412345678",
        "U1", "owner", "hash", Role.USER);
    private final User otherUser = new User("Other Two", "other@example.com", "+61412345679",
        "U2", "other", "hash", Role.USER);

    @BeforeEach
    void setUp() {
        manager = new ScrollManager();
        service = new ScrollEditService(manager);

        // S1 belongs to owner (U1), S2 belongs to otherUser (U2)
        manager.addScroll(new Scroll("S1", "Fireball", "U1",
            LocalDate.of(2026, 10, 12), Path.of("data/scrolls/S1.txt")));
        manager.addScroll(new Scroll("S2", "Ice Wall", "U2",
            LocalDate.of(2026, 10, 13), Path.of("data/scrolls/S2.txt")));
    }

    // Test that the owner can rename their scroll
    @Test
    void ownerCanRenameOwnScroll() {
        Scroll updated = service.rename(owner, "S1", "Greater Fireball");

        assertEquals("Greater Fireball", updated.getName());
        assertEquals("Greater Fireball", manager.findById("S1").orElseThrow().getName());
    }

    // Test that renaming keeps everything else the same
    @Test
    void renameKeepsIdUploaderDateAndFile() {
        Scroll updated = service.rename(owner, "S1", "Greater Fireball");

        assertEquals("S1", updated.getId());
        assertEquals("U1", updated.getUploaderId());
        assertEquals(LocalDate.of(2026, 10, 12), updated.getUploadDate());
        assertEquals(Path.of("data/scrolls/S1.txt"), updated.getStoredFile());
    }

    // Test that a user can't edit someone else's scroll
    @Test
    void otherUserCannotRenameScroll() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> service.rename(otherUser, "S1", "Stolen"));

        assertEquals(ScrollEditService.NOT_OWNER_MESSAGE, ex.getMessage());
        assertEquals("Fireball", manager.findById("S1").orElseThrow().getName());
    }

    // Test that guests can't edit scrolls
    @Test
    void guestCannotRenameScroll() {
        User guest = new User("Guest", "guest@example.com", "+61412345670",
            "G1", "guest", "hash", Role.GUEST);

        assertThrows(IllegalStateException.class,
            () -> service.rename(guest, "S1", "Guest Edit"));
    }

    // Test that nobody logged in can't edit scrolls
    @Test
    void noUserCannotRenameScroll() {
        assertThrows(IllegalStateException.class,
            () -> service.rename(null, "S1", "Nobody Edit"));
    }

    // Test that an empty name is rejected
    @Test
    void renameRejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () -> service.rename(owner, "S1", "   "));
        assertThrows(IllegalArgumentException.class, () -> service.rename(owner, "S1", null));
    }

    // Test that an empty or unknown scroll ID is rejected
    @Test
    void renameRejectsBlankOrUnknownScrollId() {
        assertThrows(IllegalArgumentException.class, () -> service.rename(owner, " ", "Name"));
        assertThrows(IllegalArgumentException.class, () -> service.rename(owner, null, "Name"));
        assertThrows(IllegalArgumentException.class, () -> service.rename(owner, "S99", "Name"));
    }

    // Test that a name used by another scroll is rejected
    @Test
    void renameRejectsNameUsedByAnotherScroll() {
        assertThrows(IllegalArgumentException.class,
            () -> service.rename(owner, "S1", "ice wall"));
        assertEquals("Fireball", manager.findById("S1").orElseThrow().getName());
    }

    // Test that extra spaces are trimmed and the ID lookup ignores case
    @Test
    void renameTrimsNameAndIgnoresIdCase() {
        Scroll updated = service.rename(owner, " s1 ", "  Greater Fireball  ");
        assertEquals("Greater Fireball", updated.getName());
    }

    // Test that the save callback runs only when the edit succeeds
    @Test
    void callbackRunsOnlyOnSuccessfulEdit() {
        List<Scroll> saved = new ArrayList<>();
        service.setOnEditSuccess(saved::add);

        assertThrows(IllegalStateException.class, () -> service.rename(otherUser, "S1", "Stolen"));
        assertTrue(saved.isEmpty());

        service.rename(owner, "S1", "Greater Fireball");
        assertEquals(1, saved.size());
        assertEquals("Greater Fireball", saved.get(0).getName());
    }

    // Test that the service needs a ScrollManager
    @Test
    void constructorRejectsNull() {
        assertThrows(NullPointerException.class, () -> new ScrollEditService(null));
    }

    @TempDir
    Path tempDir;

    // adds scroll S3 (owned by U1) with a real file containing the given text
    private Scroll addScrollWithFile(String fileName, String content) throws IOException {
        Path stored = tempDir.resolve(fileName);
        Files.writeString(stored, content);
        Scroll scroll = new Scroll("S3", "Lightning", "U1", LocalDate.of(2026, 10, 14), stored);
        manager.addScroll(scroll);
        return scroll;
    }

    // creates the new file the user picks, in a separate folder
    private Path newFile(String name, String content) throws IOException {
        Path file = tempDir.resolve("upload").resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        return file;
    }

    // Test that the owner can replace the file with a different file type
    @Test
    void ownerCanReplaceFileWithDifferentType() throws IOException {
        Scroll original = addScrollWithFile("S3.txt", "old");

        Scroll updated = service.replaceFile(owner, "S3", newFile("new.pdf", "new"));

        assertEquals(tempDir.resolve("S3.pdf"), updated.getStoredFile());
        assertEquals("new", Files.readString(updated.getStoredFile()));
        assertFalse(Files.exists(original.getStoredFile()));
        assertEquals(updated, manager.findById("S3").orElseThrow());
    }

    // Test that replacing the file keeps everything else the same
    @Test
    void replaceFileKeepsIdNameUploaderAndDate() throws IOException {
        addScrollWithFile("S3.txt", "old");

        Scroll updated = service.replaceFile(owner, "S3", newFile("new.txt", "new"));

        assertEquals("S3", updated.getId());
        assertEquals("Lightning", updated.getName());
        assertEquals("U1", updated.getUploaderId());
        assertEquals(LocalDate.of(2026, 10, 14), updated.getUploadDate());
        assertEquals(tempDir.resolve("S3.txt"), updated.getStoredFile());
        assertEquals("new", Files.readString(updated.getStoredFile()));
    }

    // Test that another user can't replace someone else's file
    @Test
    void otherUserCannotReplaceFile() throws IOException {
        Scroll original = addScrollWithFile("S3.txt", "old");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> service.replaceFile(otherUser, "S3", newFile("new.pdf", "new")));

        assertEquals(ScrollEditService.NOT_OWNER_MESSAGE, ex.getMessage());
        assertEquals("old", Files.readString(original.getStoredFile()));
    }

    // Test that guests can't replace files
    @Test
    void guestCannotReplaceFile() throws IOException {
        addScrollWithFile("S3.txt", "old");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> service.replaceFile(null, "S3", newFile("new.pdf", "new")));

        assertEquals(ScrollEditService.GUEST_MESSAGE, ex.getMessage());
    }

    // Test that a missing new file is rejected and the old file is kept
    @Test
    void missingNewFileIsRejectedAndOldFileKept() throws IOException {
        Scroll original = addScrollWithFile("S3.txt", "old");

        assertThrows(IllegalArgumentException.class,
            () -> service.replaceFile(owner, "S3", tempDir.resolve("missing.pdf")));

        assertEquals("old", Files.readString(original.getStoredFile()));
        assertEquals(original, manager.findById("S3").orElseThrow());
    }

    // Test that a successful replace triggers the save callback
    @Test
    void replaceFileCallsSaveCallback() throws IOException {
        addScrollWithFile("S3.txt", "old");
        List<Scroll> saved = new ArrayList<>();
        service.setOnEditSuccess(saved::add);

        Scroll updated = service.replaceFile(owner, "S3", newFile("new.pdf", "new"));

        assertEquals(List.of(updated), saved);
    }

    // Test that ownership is checked before asking for changes
    @Test
    void checkCanEditAllowsOwnerAndRejectsOthers() {
        assertEquals("S1", service.checkCanEdit(owner, "S1").getId());

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> service.checkCanEdit(otherUser, "S1"));
        assertEquals(ScrollEditService.NOT_OWNER_MESSAGE, ex.getMessage());

        assertThrows(IllegalStateException.class, () -> service.checkCanEdit(null, "S1"));
        assertThrows(IllegalArgumentException.class, () -> service.checkCanEdit(owner, "S99"));
    }


    // B4 + IMP-10: replacing the file keeps the download count
    @Test
    void replaceFileKeepsDownloadCount() throws IOException {
        Path stored = tempDir.resolve("S4.txt");
        Files.writeString(stored, "old");
        manager.addScroll(new Scroll("S4", "Storm", "U1",
            LocalDate.of(2026, 10, 15), stored, 3));

        Scroll updated = service.replaceFile(owner, "S4", newFile("new.pdf", "new"));

        assertEquals(3, updated.getDownloadCount());
    }


    // IMP-10: if saving fails, the original file and scroll are kept
    @Test
    void failedSaveKeepsOriginalFileAndScroll() throws IOException {
        Scroll original = addScrollWithFile("S3.txt", "old");
        service.setOnEditSuccess(scroll -> {
            throw new IllegalStateException("save failed");
        });

        assertThrows(IllegalStateException.class,
            () -> service.replaceFile(owner, "S3", newFile("new.pdf", "new")));

        assertEquals("old", Files.readString(original.getStoredFile()));
        assertEquals(original, manager.findById("S3").orElseThrow());
        assertFalse(Files.exists(tempDir.resolve("S3.pdf")));
    }
    
}