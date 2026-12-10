package vsas;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScrollUploadServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-10-12T10:00:00Z"), ZoneOffset.UTC);
    private static final User ALICE = new User("Alice Smith", "alice@email.com", "0412345678", "U1", "alice", "h", Role.USER);
    private static final User GUEST = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);

    @TempDir
    Path tempDir;

    private Path storageDir;
    private ScrollManager scrolls;
    private ScrollUploadService service;

    @BeforeEach
    void setUp() {
        storageDir = tempDir.resolve("scrolls");
        scrolls = new ScrollManager();
        service = new ScrollUploadService(scrolls, storageDir, FIXED_CLOCK);
    }

    private Path sourceFile(String fileName, String content) throws IOException {
        return Files.writeString(tempDir.resolve(fileName), content);
    }

    private boolean storageIsEmpty() throws IOException {
        if (!Files.exists(storageDir)) {
            return true;
        }
        try (var files = Files.list(storageDir)) {
            return files.findAny().isEmpty();
        }
    }

    // --- successful uploads ---

    @Test
    void uploadStoresFileAndRecordsDetails() throws IOException {
        Path source = sourceFile("fire.txt", "Ignis!");

        Scroll scroll = service.upload(ALICE, "S1", "Fireball", source);

        assertEquals("S1", scroll.getId());
        assertEquals("Fireball", scroll.getName());
        assertEquals("U1", scroll.getUploaderId());
        assertEquals(LocalDate.of(2026, 10, 12), scroll.getUploadDate());
        assertEquals(storageDir.resolve("S1.txt"), scroll.getStoredFile());
        assertEquals("Ignis!", Files.readString(scroll.getStoredFile()));
        assertEquals(scroll, scrolls.findById("S1").orElseThrow());
    }

    @Test
    void acceptsAllAllowedExtensionsInAnyCase() throws IOException {
        service.upload(ALICE, "S1", "One", sourceFile("a.txt", "1"));
        service.upload(ALICE, "S2", "Two", sourceFile("b.md", "2"));
        service.upload(ALICE, "S3", "Three", sourceFile("c.spell", "3"));
        Scroll upper = service.upload(ALICE, "S4", "Four", sourceFile("d.TXT", "4"));

        assertEquals(4, scrolls.getScrolls().size());
        assertEquals(storageDir.resolve("S4.txt"), upper.getStoredFile());
    }

    @Test
    void adminCanUpload() throws IOException {
        User admin = new User("Administrator", "", "", "admin", "admin", "h", Role.ADMIN);

        Scroll scroll = service.upload(admin, "S1", "Fireball", sourceFile("fire.txt", "x"));

        assertEquals("admin", scroll.getUploaderId());
    }

    @Test
    void trimsIdAndName() throws IOException {
        Scroll scroll = service.upload(ALICE, "  S1 ", " Fireball  ", sourceFile("fire.txt", "x"));

        assertEquals("S1", scroll.getId());
        assertEquals("Fireball", scroll.getName());
    }

    // --- duplicates ---

    @Test
    void rejectsDuplicateName() throws IOException {
        service.upload(ALICE, "S1", "Fireball", sourceFile("a.txt", "1"));

        Path second = sourceFile("b.txt", "2");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.upload(ALICE, "S2", "FIREBALL", second));
        assertTrue(e.getMessage().contains("name already exists"));
        assertEquals(1, scrolls.getScrolls().size());
        assertFalse(Files.exists(storageDir.resolve("S2.txt")));
    }

    @Test
    void rejectsDuplicateId() throws IOException {
        service.upload(ALICE, "S1", "Fireball", sourceFile("a.txt", "1"));

        Path second = sourceFile("b.txt", "2");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.upload(ALICE, "s1", "Ice Wall", second));
        assertTrue(e.getMessage().contains("ID already exists"));
        assertEquals(1, scrolls.getScrolls().size());
        assertEquals("1", Files.readString(storageDir.resolve("S1.txt")));   // original not overwritten
    }

    // --- missing or invalid file ---

    @Test
    void rejectsMissingFile() throws IOException {
        Path missing = tempDir.resolve("nope.txt");

        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "S1", "Fireball", missing));
        assertTrue(scrolls.getScrolls().isEmpty());
        assertTrue(storageIsEmpty());
    }

    @Test
    void rejectsNullFile() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "S1", "Fireball", null));
        assertTrue(storageIsEmpty());
    }

    @Test
    void rejectsDirectoryInsteadOfFile() throws IOException {
        Path folder = Files.createDirectory(tempDir.resolve("folder.txt"));

        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "S1", "Fireball", folder));
        assertTrue(storageIsEmpty());
    }

        @Test
    void acceptsAnyFileType() throws IOException {
        Scroll pdf = service.upload(ALICE, "S1", "Fireball", sourceFile("fire.pdf", "x"));
        Scroll noExtension = service.upload(ALICE, "S2", "Plain", sourceFile("fire", "y"));

        assertEquals(storageDir.resolve("S1.pdf"), pdf.getStoredFile());
        assertEquals(storageDir.resolve("S2"), noExtension.getStoredFile());
        assertEquals(2, scrolls.getScrolls().size());
    }

    @Test
    void keepsBinaryContentUnchanged() throws IOException {
        byte[] bytes = {(byte) 0x89, 'P', 'N', 'G', 0, 1, 2, (byte) 0xFF};
        Path image = sourceFile("picture.png", "");
        Files.write(image, bytes);

        Scroll scroll = service.upload(ALICE, "S1", "Picture", image);

        assertArrayEquals(bytes, Files.readAllBytes(scroll.getStoredFile()));
    }

    @Test
    void ignoresUnsafeCharactersInExtension() throws IOException {
        Scroll scroll = service.upload(ALICE, "S1", "Odd", sourceFile("odd.p$f", "x"));

        assertEquals(storageDir.resolve("S1"), scroll.getStoredFile());
    }

    @Test
    void failsWithIoErrorWhenStorageCannotBeCreated() throws IOException {
        Path blocked = Files.writeString(tempDir.resolve("blocked"), "not a folder");
        ScrollUploadService broken = new ScrollUploadService(scrolls, blocked, FIXED_CLOCK);
        Path source = sourceFile("fire.txt", "x");

        assertThrows(IOException.class, () -> broken.upload(ALICE, "S1", "Fireball", source));
        assertTrue(scrolls.getScrolls().isEmpty());
    }

    // --- invalid ID or name ---

    @Test
    void rejectsBlankIdOrName() throws IOException {
        Path source = sourceFile("fire.txt", "x");

        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "  ", "Fireball", source));
        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, null, "Fireball", source));
        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "S1", "", source));
        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "S1", null, source));
        assertTrue(storageIsEmpty());
    }

    @Test
    void rejectsIdThatIsNotSafeAsFileName() throws IOException {
        Path source = sourceFile("fire.txt", "x");

        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "../evil", "Fireball", source));
        assertThrows(IllegalArgumentException.class, () -> service.upload(ALICE, "S 1", "Fireball", source));
        assertTrue(storageIsEmpty());
        assertFalse(Files.exists(tempDir.resolve("evil.txt")));
    }

    // --- guests ---

    @Test
    void guestCannotUpload() throws IOException {
        Path source = sourceFile("fire.txt", "x");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> service.upload(GUEST, "S1", "Fireball", source));
        assertEquals(ScrollUploadService.GUEST_MESSAGE, e.getMessage());
        assertTrue(scrolls.getScrolls().isEmpty());
        assertTrue(storageIsEmpty());
    }

    @Test
    void noUserCannotUpload() throws IOException {
        Path source = sourceFile("fire.txt", "x");

        assertThrows(IllegalStateException.class, () -> service.upload(null, "S1", "Fireball", source));
        assertTrue(storageIsEmpty());
    }

    // --- setup ---

    @Test
    void defaultStorageFolderIsDataScrolls() {
        assertEquals(Path.of("data", "scrolls"), ScrollUploadService.DEFAULT_STORAGE_DIR);
    }

    @Test
    void constructorRejectsNulls() {
        assertThrows(NullPointerException.class, () -> new ScrollUploadService(null, storageDir, FIXED_CLOCK));
        assertThrows(NullPointerException.class, () -> new ScrollUploadService(scrolls, null, FIXED_CLOCK));
        assertThrows(NullPointerException.class, () -> new ScrollUploadService(scrolls, storageDir, null));
    }

    // --- IMP-13: Validate scroll details before file selection ---

    @Test
    void rejectsBlankNameBeforeFileSelection() {
        ScrollManager manager = new ScrollManager();

        ScrollUploadService service = new ScrollUploadService(
                manager,
                Path.of("data", "scrolls"),
                Clock.systemDefaultZone()
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.validateScrollDetails("S1", "   ")
        );

        assertEquals(
                "Scroll name cannot be empty",
                ex.getMessage()
        );
    }

    @Test
    void rejectsDuplicateNameBeforeFileSelection() {
        ScrollManager manager = new ScrollManager();

        manager.addScroll(new Scroll(
                "S1",
                "Fireball",
                "U1",
                LocalDate.of(2026, 10, 12),
                Path.of("S1.txt")
        ));

        ScrollUploadService service = new ScrollUploadService(
                manager,
                Path.of("data", "scrolls"),
                Clock.systemDefaultZone()
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.validateScrollDetails("S2", "Fireball")
        );

        assertEquals(
                "Scroll name already exists: Fireball",
                ex.getMessage()
        );
    }

    @Test
    void rejectsDuplicateIdBeforeFileSelection() {
        ScrollManager manager = new ScrollManager();

        manager.addScroll(new Scroll(
                "S1",
                "Fireball",
                "U1",
                LocalDate.of(2026, 10, 12),
                Path.of("S1.txt")
        ));

        ScrollUploadService service = new ScrollUploadService(
                manager,
                Path.of("data", "scrolls"),
                Clock.systemDefaultZone()
        );

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> service.validateScrollDetails("S1", "Ice Lance")
        );

        assertEquals(
                "Scroll ID already exists: S1",
                ex.getMessage()
        );
    }

    @Test
    void acceptsValidScrollDetailsBeforeFileSelection() {
        ScrollManager manager = new ScrollManager();

        ScrollUploadService service = new ScrollUploadService(
                manager,
                Path.of("data", "scrolls"),
                Clock.systemDefaultZone()
        );

        assertDoesNotThrow(
                () -> service.validateScrollDetails("S1", "Fireball")
        );
    }

    // --- B4: Upload statistics ---

    @Test
    void successfulUploadRecordsUploadCount() throws IOException {
        Path source = sourceFile("fire.txt", "Ignis!");

        Scroll scroll = service.upload(
                ALICE,
                "S1",
                "Fireball",
                source
        );

        assertEquals(1, scroll.getUploadCount());
        assertEquals(0, scroll.getDownloadCount());

        Scroll saved = scrolls.findById("S1").orElseThrow();

        assertEquals(1, saved.getUploadCount());
        assertEquals(0, saved.getDownloadCount());
    }

    @Test
    void failedUploadDoesNotAddToStatistics() throws IOException {
        Path source = sourceFile("fire.txt", "Ignis!");

        service.upload(ALICE, "S1", "Fireball", source);

        int uploadsBefore = scrolls.getScrolls().stream()
                .mapToInt(Scroll::getUploadCount)
                .sum();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.upload(
                        ALICE,
                        "S1",
                        "Another Scroll",
                        source
                )
        );

        int uploadsAfter = scrolls.getScrolls().stream()
                .mapToInt(Scroll::getUploadCount)
                .sum();

        assertEquals(uploadsBefore, uploadsAfter);
        assertEquals(1, uploadsAfter);
    }
}
