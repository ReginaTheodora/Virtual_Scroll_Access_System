package vsas;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScrollDownloadServiceTest {

    @TempDir
    Path tempDir;

    private final ScrollDownloadService service =
            new ScrollDownloadService();

    private User createUser() {
        return new User(
                "Anton Lee",
                "antonlee@example.com",
                "+61412345678",
                "U001",
                "antonlee",
                "hashedPassword",
                Role.USER
        );
    }

    private Scroll createScroll(Path storedFile) {
        return new Scroll(
                "S001",
                "Lecture Notes",
                "U001",
                LocalDate.now(),
                storedFile
        );
    }

    // =========================
    // D2: Successful Download
    // =========================

    @Test
    void loggedInUserCanDownloadScroll() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Hello VSAS!");

        Path destination = tempDir.resolve("downloaded.txt");

        service.download(
                createUser(),
                createScroll(source),
                destination
        );

        assertTrue(Files.exists(destination));
        assertEquals("Hello VSAS!", Files.readString(destination));
        assertEquals("Hello VSAS!", Files.readString(source));
    }

    // =========================
    // D2: Guest Restrictions
    // =========================

    @Test
    void unauthenticatedUserCannotDownload() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Secret scroll");

        Path destination = tempDir.resolve("downloaded.txt");

        assertThrows(
                IllegalStateException.class,
                () -> service.download(
                        null,
                        createScroll(source),
                        destination
                )
        );

        assertFalse(Files.exists(destination));
    }

    // =========================
    // D2: Missing File
    // =========================

    @Test
    void missingScrollFileShouldFail() {
        Path missingFile = tempDir.resolve("missing.txt");
        Path destination = tempDir.resolve("downloaded.txt");

        assertThrows(
                IOException.class,
                () -> service.download(
                        createUser(),
                        createScroll(missingFile),
                        destination
                )
        );

        assertFalse(Files.exists(destination));
    }

    // =========================
    // D2: Download Failure
    // =========================

    @Test
    void existingDestinationShouldNotBeOverwritten()
            throws IOException {

        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Original content");

        Path destination = tempDir.resolve("downloaded.txt");
        Files.writeString(destination, "Existing content");

        assertThrows(
                IOException.class,
                () -> service.download(
                        createUser(),
                        createScroll(source),
                        destination
                )
        );

        assertEquals(
                "Existing content",
                Files.readString(destination)
        );
    }

    // =========================
    // D2: Invalid Input
    // =========================

    @Test
    void nullDestinationShouldBeRejected() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Scroll content");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.download(
                        createUser(),
                        createScroll(source),
                        null
                )
        );
    }

    @Test
    void guestCannotDownloadScroll() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Hello VSAS!");

        Path destination = tempDir.resolve("downloaded.txt");

        User guest = new User(
                "Guest",
                "",
                "",
                "G001",
                "guest",
                null,
                Role.GUEST
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.download(
                        guest,
                        createScroll(source),
                        destination
                )
        );

        assertFalse(Files.exists(destination));
    }

    // =========================
    // B4: Download Statistics
    // =========================

    @Test
    void successfulDownloadIncrementsCount() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Hello VSAS!");

        Scroll scroll = createScroll(source);

        assertEquals(0, scroll.getDownloadCount());

        service.download(
                createUser(),
                scroll,
                tempDir.resolve("downloaded.txt")
        );

        assertEquals(1, scroll.getDownloadCount());

        // A second successful download increments the count again.
        service.download(
                createUser(),
                scroll,
                tempDir.resolve("downloaded-again.txt")
        );

        assertEquals(2, scroll.getDownloadCount());
    }

    @Test
    void failedDownloadDoesNotIncrementCount() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Hello VSAS!");

        Scroll scroll = createScroll(source);

        // D2: Existing destination must not be overwritten.
        Path destination = tempDir.resolve("downloaded.txt");
        Files.writeString(destination, "Existing content");

        assertThrows(
                IOException.class,
                () -> service.download(
                        createUser(),
                        scroll,
                        destination
                )
        );

        // B4: Failed downloads must not be counted.
        assertEquals(0, scroll.getDownloadCount());
    }

    @Test
    void guestDownloadDoesNotIncrementCount() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Hello VSAS!");

        Scroll scroll = createScroll(source);

        User guest = new User(
                "Guest",
                "",
                "",
                "G001",
                "guest",
                null,
                Role.GUEST
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.download(
                        guest,
                        scroll,
                        tempDir.resolve("downloaded.txt")
                )
        );

        assertEquals(0, scroll.getDownloadCount());
    }

    @Test
    void successfulDownloadTriggersStatisticsCallback()
            throws IOException {

        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Hello VSAS!");

        Scroll scroll = createScroll(source);

        // Track how many times the persistence callback runs.
        java.util.concurrent.atomic.AtomicInteger callbackCount =
                new java.util.concurrent.atomic.AtomicInteger();

        service.setOnDownloadSuccess(downloadedScroll -> {
            assertSame(scroll, downloadedScroll);
            assertEquals(1, downloadedScroll.getDownloadCount());
            callbackCount.incrementAndGet();
        });

        service.download(
                createUser(),
                scroll,
                tempDir.resolve("downloaded.txt")
        );

        // B4: Callback runs once after a successful download.
        assertEquals(1, callbackCount.get());
    }

    // IMP-11: A logged-in user can download another user's scroll.
    @Test
    void loggedInUserCanDownloadAnotherUsersScroll()
            throws IOException {

        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Shared lecture notes");

        // Scroll belongs to U001.
        Scroll scroll = createScroll(source);

        // Different registered user: U002.
        User anotherUser = new User(
                "Bella Smith",
                "bella@example.com",
                "+61498765432",
                "U002",
                "bella",
                "hashedPassword",
                Role.USER
        );

        Path destination = tempDir.resolve("downloaded.txt");

        service.downloadWithOption(
                anotherUser,
                scroll,
                destination,
                false
        );

        assertEquals("U001", scroll.getUploaderId());
        assertTrue(Files.exists(destination));

        // Verify that the downloaded content is identical.
        assertEquals(
                Files.readString(source),
                Files.readString(destination)
        );

        // B4: Successful download increments the count.
        assertEquals(1, scroll.getDownloadCount());
    }

    // IMP-11: Keep Both should create numbered copies.
    @Test
    void keepBothCreatesNumberedFiles() throws IOException {
        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Shared scroll content");

        Scroll scroll = createScroll(source);
        User user = createUser();

        Path destination = tempDir.resolve("adeline166.md");

        // First download
        service.downloadWithOption(user, scroll, destination, false);

        // Second download: keep both
        service.downloadWithOption(user, scroll, destination, false);

        // Third download: keep both again
        service.downloadWithOption(user, scroll, destination, false);

        assertTrue(Files.exists(destination));
        assertTrue(Files.exists(tempDir.resolve("adeline166(1).md")));
        assertTrue(Files.exists(tempDir.resolve("adeline166(2).md")));

        assertEquals(
                "Shared scroll content",
                Files.readString(tempDir.resolve("adeline166(2).md"))
        );

        // B4: Three successful downloads
        assertEquals(3, scroll.getDownloadCount());
    }

    // IMP-11: Explicit Replace overwrites the destination.
    @Test
    void replaceExistingFileWhenExplicitlySelected()
            throws IOException {

        Path source = tempDir.resolve("original.txt");
        Files.writeString(source, "Updated scroll content");

        Path destination = tempDir.resolve("downloaded.txt");
        Files.writeString(destination, "Old content");

        Scroll scroll = createScroll(source);

        service.downloadWithOption(
                createUser(),
                scroll,
                destination,
                true
        );

        assertEquals(
                "Updated scroll content",
                Files.readString(destination)
        );

        // The original stored scroll remains unchanged.
        assertEquals(
                "Updated scroll content",
                Files.readString(source)
        );

        assertEquals(1, scroll.getDownloadCount());
    }
}
