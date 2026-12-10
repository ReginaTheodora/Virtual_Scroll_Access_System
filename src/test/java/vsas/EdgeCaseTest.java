package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.stream.Stream;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Extra edge-case tests for less common paths (empty/null input,
 * unusual file names, very large files, failed saves).
 */
class EdgeCaseTest {

    @TempDir
    Path tempDir;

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

    private final User owner = new User("Owner One", "owner@example.com", "+61412345678",
        "U1", "owner", "hashed:secret", Role.USER);
    private final User guest = new User("Guest", "guest@example.com", "+61412345670",
        "G1", "guest", "hash", Role.GUEST);

    private Scroll scrollWithFile(String fileName, String content) throws IOException {
        Path file = tempDir.resolve(fileName);
        Files.writeString(file, content);
        return new Scroll("S1", "Fireball", "U1", LocalDate.of(2026, 10, 12), file);
    }

    // creates a big empty file quickly (without writing every byte)
    private Path bigFile(String fileName, long megabytes) throws IOException {
        Path file = tempDir.resolve(fileName);
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "rw")) {
            raf.setLength(megabytes * 1024 * 1024);
        }
        return file;
    }

    // ---------- ContactValidator ----------

    @Test
    void emailEdgeCasesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ContactValidator.validateEmail(null));
        assertThrows(IllegalArgumentException.class,
            () -> ContactValidator.validateEmail("a".repeat(65) + "@example.com"));
        assertThrows(IllegalArgumentException.class,
            () -> ContactValidator.validateEmail("user@localhost"));
        assertThrows(IllegalArgumentException.class,
            () -> ContactValidator.validateEmail("user@" + "a".repeat(60) + "." + "b".repeat(60)
                + "." + "c".repeat(60) + "." + "d".repeat(60) + "." + "e".repeat(60) + ".com"));
        assertThrows(IllegalArgumentException.class,
            () -> ContactValidator.validateEmail("user@example..com"));
        assertThrows(IllegalArgumentException.class,
            () -> ContactValidator.validateEmail("user@example.c0m"));
    }

    @Test
    void nullPhoneIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ContactValidator.validatePhone(null));
    }

    // ---------- UserManager ----------

    @Test
    void createUserWithRoleRejectsEachBlankField() {
        UserManager users = new UserManager();

        assertThrows(IllegalArgumentException.class, () -> users.createUserWithRole(
            null, "a@example.com", "+61412345678", "N1", "n", "hash", Role.USER));
        assertThrows(IllegalArgumentException.class, () -> users.createUserWithRole(
            "Name", " ", "+61412345678", "N1", "n", "hash", Role.USER));
        assertThrows(IllegalArgumentException.class, () -> users.createUserWithRole(
            "Name", "a@example.com", " ", "N1", "n", "hash", Role.USER));
        assertThrows(IllegalArgumentException.class, () -> users.createUserWithRole(
            "Name", "a@example.com", "+61412345678", " ", "n", "hash", Role.USER));
        assertThrows(IllegalArgumentException.class, () -> users.createUserWithRole(
            "Name", "a@example.com", "+61412345678", "N1", " ", "hash", Role.USER));
        assertThrows(IllegalArgumentException.class, () -> users.createUserWithRole(
            "Name", "a@example.com", "+61412345678", "N1", "n", " ", Role.USER));
        assertTrue(users.getUsers().isEmpty());
    }

    @Test
    void updateProfileRejectsEachMissingField() {
        UserManager users = new UserManager();
        users.addUser(owner);

        assertThrows(IllegalArgumentException.class,
            () -> users.updateProfile(owner, null, "a@example.com", "+61412345678"));
        assertThrows(IllegalArgumentException.class,
            () -> users.updateProfile(owner, "Name", null, "+61412345678"));
        assertThrows(IllegalArgumentException.class,
            () -> users.updateProfile(owner, "Name", " ", "+61412345678"));
        assertThrows(IllegalArgumentException.class,
            () -> users.updateProfile(owner, "Name", "a@example.com", null));
        assertThrows(IllegalArgumentException.class,
            () -> users.updateProfile(owner, "Name", "a@example.com", " "));
        assertEquals("Owner One", owner.getFullName());
    }

    @Test
    void changePasswordRejectsMissingPasswords() {
        UserManager users = new UserManager();
        users.addUser(owner);

        assertThrows(IllegalArgumentException.class,
            () -> users.changePassword(owner, null, "newpass", FAKE_HASHER));
        assertThrows(IllegalArgumentException.class,
            () -> users.changePassword(owner, "", "newpass", FAKE_HASHER));
        assertThrows(IllegalArgumentException.class,
            () -> users.changePassword(owner, "secret", null, FAKE_HASHER));
        assertThrows(IllegalArgumentException.class,
            () -> users.changePassword(owner, "secret", " ", FAKE_HASHER));
        assertEquals("hashed:secret", owner.getPasswordHash());
    }

    // ---------- ScrollDownloadService (Replace / Keep Both) ----------

    @Test
    void downloadWithOptionRejectsBadInput() throws IOException {
        ScrollDownloadService service = new ScrollDownloadService();
        Scroll scroll = scrollWithFile("S1.txt", "hello");
        Scroll missing = new Scroll("S2", "Gone", "U1", LocalDate.of(2026, 10, 12),
            tempDir.resolve("missing.txt"));
        Path out = tempDir.resolve("out.txt");

        assertThrows(IllegalStateException.class,
            () -> service.downloadWithOption(null, scroll, out, true));
        assertThrows(IllegalStateException.class,
            () -> service.downloadWithOption(guest, scroll, out, true));
        assertThrows(IllegalArgumentException.class,
            () -> service.downloadWithOption(owner, scroll, null, true));
        assertThrows(IOException.class,
            () -> service.downloadWithOption(owner, missing, out, true));
        assertThrows(IllegalArgumentException.class,
            () -> service.downloadWithOption(owner, scroll, scroll.getStoredFile(), true));
        assertEquals(0, scroll.getDownloadCount());
    }

    @Test
    void keepBothCreatesNewFileWithAndWithoutFileType() throws IOException {
        ScrollDownloadService service = new ScrollDownloadService();
        Scroll scroll = scrollWithFile("S1.txt", "hello");
        Path downloads = Files.createDirectories(tempDir.resolve("downloads"));
        Files.writeString(downloads.resolve("out.txt"), "existing");
        Files.writeString(downloads.resolve("noext"), "existing");

        service.downloadWithOption(owner, scroll, downloads.resolve("out.txt"), false);
        service.downloadWithOption(owner, scroll, downloads.resolve("noext"), false);

        try (Stream<Path> files = Files.list(downloads)) {
            assertEquals(4, files.count());
        }
        assertEquals("existing", Files.readString(downloads.resolve("out.txt")));
        assertEquals(2, scroll.getDownloadCount());
    }

    // ---------- ScrollPreviewService (images and PDFs) ----------

    @Test
    void previewImageChecksEachImageType() throws IOException {
        ScrollPreviewService service = new ScrollPreviewService();

        for (String name : new String[] {"bad.jpg", "bad.jpeg", "bad.gif"}) {
            Scroll scroll = scrollWithFile(name, "not really an image");
            assertThrows(IOException.class, () -> service.previewImage(scroll));
        }
    }

    @Test
    void previewImageRejectsMissingAndTooLargeFiles() throws IOException {
        ScrollPreviewService service = new ScrollPreviewService();
        Scroll missing = new Scroll("S2", "Gone", "U1", LocalDate.of(2026, 10, 12),
            tempDir.resolve("missing.png"));
        Scroll huge = new Scroll("S3", "Huge", "U1", LocalDate.of(2026, 10, 12),
            bigFile("huge.png", 16));

        assertThrows(IOException.class, () -> service.previewImage(missing));
        assertThrows(IOException.class, () -> service.previewImage(huge));
    }

    @Test
    void pdfPreviewRejectsWrongTypeMissingAndTooLargeFiles() throws IOException {
        ScrollPreviewService service = new ScrollPreviewService();
        Scroll notPdf = scrollWithFile("notes.txt", "text");
        Scroll missing = new Scroll("S2", "Gone", "U1", LocalDate.of(2026, 10, 12),
            tempDir.resolve("missing.pdf"));
        Scroll huge = new Scroll("S3", "Huge", "U1", LocalDate.of(2026, 10, 12),
            bigFile("huge.pdf", 21));

        assertThrows(IllegalArgumentException.class, () -> service.getPdfPageCount(notPdf));
        assertThrows(IOException.class, () -> service.getPdfPageCount(missing));
        assertThrows(IOException.class, () -> service.getPdfPageCount(huge));
    }

    @Test
    void pdfPreviewRejectsPageNumbersOutsideTheDocument() throws IOException {
        Path pdf = tempDir.resolve("one-page.pdf");
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            document.save(pdf.toFile());
        }
        Scroll scroll = new Scroll("S1", "Doc", "U1", LocalDate.of(2026, 10, 12), pdf);
        ScrollPreviewService service = new ScrollPreviewService();

        assertEquals(1, service.getPdfPageCount(scroll));
        assertThrows(IllegalArgumentException.class, () -> service.previewPdfPage(scroll, -1));
        assertThrows(IllegalArgumentException.class, () -> service.previewPdfPage(scroll, 1));
    }

    // ---------- ScrollEditService ----------

    @Test
    void replaceFileRejectsNullFile() throws IOException {
        ScrollManager manager = new ScrollManager();
        manager.addScroll(scrollWithFile("S1.txt", "old"));
        ScrollEditService service = new ScrollEditService(manager);

        assertThrows(IllegalArgumentException.class, () -> service.replaceFile(owner, "S1", null));
    }

    @Test
    void failedSaveWithSameFileTypeKeepsTheScroll() throws IOException {
        ScrollManager manager = new ScrollManager();
        Scroll original = scrollWithFile("S1.txt", "old");
        manager.addScroll(original);
        ScrollEditService service = new ScrollEditService(manager);
        service.setOnEditSuccess(scroll -> {
            throw new IllegalStateException("save failed");
        });
        Path newFile = Files.createDirectories(tempDir.resolve("upload")).resolve("new.txt");
        Files.writeString(newFile, "new");

        assertThrows(IllegalStateException.class, () -> service.replaceFile(owner, "S1", newFile));

        assertEquals(original, manager.findById("S1").orElseThrow());
        assertTrue(Files.exists(original.getStoredFile()));
    }

    // ---------- ScrollUploadService and Scroll ----------

    @Test
    void unusualFileNamesHaveNoFileType() {
        assertEquals("", ScrollUploadService.extensionOf(Path.of("file.")));
        assertEquals("", ScrollUploadService.extensionOf(Path.of(".hidden")));
    }

    @Test
    void downloadCountCannotGoPastTheMaximum() {
        Scroll scroll = new Scroll("S1", "Fireball", "U1", LocalDate.of(2026, 10, 12),
            Path.of("data/scrolls/S1.txt"), Integer.MAX_VALUE);

        assertThrows(IllegalStateException.class, scroll::incrementDownloadCount);
    }
}