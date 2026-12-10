
package vsas;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataStorageTest {

    // Create temporary directory for testing
    @TempDir
    Path tempDir;

    // Test that user data can be saved and loaded correctly
    @Test
    void saveAndLoadUsers() throws Exception {
        Path filePath = tempDir.resolve("users.txt");

        User user = new User(
                "Chris Evans",
                "chris@example.com",
                "0412345678",
                "U001",
                "chris",
                "hashedPassword123",
                Role.USER
        );

        DataStorage.saveUsers(List.of(user), filePath);

        List<User> loadedUsers = DataStorage.loadUsers(filePath);

        assertEquals(1, loadedUsers.size());
        assertEquals("Chris Evans", loadedUsers.get(0).getFullName());
        assertEquals("chris", loadedUsers.get(0).getUsername());
        assertEquals("hashedPassword123",
                loadedUsers.get(0).getPasswordHash());
        assertEquals(Role.USER, loadedUsers.get(0).getRole());
    }

    // Test that loading a missing file returns an empty list
    @Test
    void loadUsersReturnsEmptyListWhenFileMissing() throws Exception {
        Path filePath = tempDir.resolve("missing.txt");

        List<User> loadedUsers = DataStorage.loadUsers(filePath);

        assertTrue(loadedUsers.isEmpty());
    }

    // Test that blank lines in the file are skipped
    @Test
    void loadUsersSkipsBlankLines() throws Exception {
        Path filePath = tempDir.resolve("users.txt");

        Files.writeString(filePath,
                "\nU001\tChris Evans\tchris@example.com\t0412345678\tchris\thashedPassword123\tUSER\n"
        );

        List<User> loadedUsers = DataStorage.loadUsers(filePath);

        assertEquals(1, loadedUsers.size());
        assertEquals("Chris Evans", loadedUsers.get(0).getFullName());
    }

    // Test that invalid user data causes an IOException
    @Test
    void loadUsersRejectsInvalidData() throws Exception {
        Path filePath = tempDir.resolve("invalid.txt");

        Files.writeString(
                filePath,
                "U001\tChris Evans\tchris@example.com"
        );

        assertThrows(IOException.class, () -> {
            DataStorage.loadUsers(filePath);
        });
    }

    // Test that a DataStorage object can be created
    @Test
    void dataStorageCanBeCreated() {
        DataStorage storage = new DataStorage();
        assertNotNull(storage);
    }

    @Test
    void saveAndLoadScrolls() throws Exception {
        Path filePath = tempDir.resolve("scrolls.txt");

        Scroll scroll = new Scroll(
                "S001",
                "Sample Scroll",
                "U001",
                LocalDate.of(2026, 10, 15),
                Path.of("scrolls/notes.pdf")
        );

        DataStorage.saveScrolls(List.of(scroll), filePath);

        List<Scroll> loadedScrolls = DataStorage.loadScrolls(filePath);

        assertEquals(1, loadedScrolls.size());
        assertEquals("S001", loadedScrolls.get(0).getId());
        assertEquals("Sample Scroll", loadedScrolls.get(0).getName());
        assertEquals("U001", loadedScrolls.get(0).getUploaderId());
        assertEquals(
                LocalDate.of(2026, 10, 15),
                loadedScrolls.get(0).getUploadDate()
        );
        assertEquals(
                Path.of("scrolls/notes.pdf"),
                loadedScrolls.get(0).getStoredFile()
        );
    }

    // Test loading a missing scroll file returns an empty list
    @Test
    void loadScrollsReturnsEmptyListWhenFileMissing() throws Exception {
        Path filePath = tempDir.resolve("missing_scrolls.txt");

        List<Scroll> loadedScrolls = DataStorage.loadScrolls(filePath);

        assertTrue(loadedScrolls.isEmpty());
    }

    // Test that blank lines in the scroll file are skipped
    @Test
    void loadScrollsSkipsBlankLines() throws Exception {
        Path filePath = tempDir.resolve("scrolls.txt");

        Files.writeString(
                filePath,
                "\nS001\tSample Scroll\tU001\t2026-10-15\tscrolls/notes.pdf\n"
        );

        List<Scroll> loadedScrolls = DataStorage.loadScrolls(filePath);

        assertEquals(1, loadedScrolls.size());
        assertEquals("Sample Scroll", loadedScrolls.get(0).getName());
    }

    // Test that invalid scroll data causes an IOException
    @Test
    void loadScrollsRejectsInvalidData() throws Exception {
        Path filePath = tempDir.resolve("invalid_scrolls.txt");

        Files.writeString(
                filePath,
                "S001\tSample Scroll\tU001"
        );

        assertThrows(IOException.class, () -> {
            DataStorage.loadScrolls(filePath);
        });
    }

    // Test that updated data persists after a restart
    @Test
    void updatedUsersPersistAfterRestart() throws Exception {
        Path filePath = tempDir.resolve("users.txt");

        User original = new User(
                "Chris Evans",
                "chris@example.com",
                "0412345678",
                "U001",
                "chris",
                "hash1",
                Role.USER
        );

        DataStorage.saveUsers(List.of(original), filePath);

        List<User> loaded =
                new java.util.ArrayList<>(DataStorage.loadUsers(filePath));

        loaded.add(new User(
                "Anna Lee",
                "anna@example.com",
                "0412345679",
                "U002",
                "anna",
                "hash2",
                Role.USER
        ));

        DataStorage.saveUsers(loaded, filePath);

        List<User> reloaded = DataStorage.loadUsers(filePath);

        assertEquals(2, reloaded.size());
        assertEquals("U001", reloaded.get(0).getId());
        assertEquals("U002", reloaded.get(1).getId());
    }

    // Test that the password hash is preserved exactly
    @Test
    void passwordHashIsPreservedExactly() throws Exception {
        Path filePath = tempDir.resolve("users.txt");
        String hash = "c2FsdA==:aGFzaGVkUGFzc3dvcmQ=";

        DataStorage.saveUsers(List.of(new User(
                "Chris Evans",
                "chris@example.com",
                "0412345678",
                "U001",
                "chris",
                hash,
                Role.USER
        )), filePath);

        assertEquals(
                hash,
                DataStorage.loadUsers(filePath).get(0).getPasswordHash()
        );
    }

    // Test that an unknown role causes an IOException
    @Test
    void loadUsersRejectsUnknownRole() throws Exception {
        Path filePath = tempDir.resolve("users.txt");

        Files.writeString(
                filePath,
                "U001\tChris Evans\tchris@example.com\t0412345678\tchris\thash\tWIZARD\n"
        );

        IOException ex = assertThrows(
                IOException.class,
                () -> DataStorage.loadUsers(filePath)
        );

        assertTrue(ex.getMessage().contains("line 1"));
    }

    // Test that an invalid date causes an IOException
    @Test
    void loadScrollsRejectsInvalidDate() throws Exception {
        Path filePath = tempDir.resolve("scrolls.txt");

        Files.writeString(
                filePath,
                "S001\tSample Scroll\tU001\tnot-a-date\tscrolls/notes.pdf\n"
        );

        IOException ex = assertThrows(
                IOException.class,
                () -> DataStorage.loadScrolls(filePath)
        );

        assertTrue(ex.getMessage().contains("line 1"));
    }

    // Test that tabs and line breaks in fields are rejected
    @Test
    void saveUsersRejectsTabsAndLineBreaksInFields() {
        Path filePath = tempDir.resolve("users.txt");

        User withTab = new User(
                "Chris\tEvans", "chris@example.com",
                "0412345678", "U001", "chris", "hash", Role.USER
        );

        User withNewLine = new User(
                "Chris\nEvans", "chris@example.com",
                "0412345678", "U001", "chris", "hash", Role.USER
        );

        User withCarriageReturn = new User(
                "Chris\rEvans", "chris@example.com",
                "0412345678", "U001", "chris", "hash", Role.USER
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DataStorage.saveUsers(List.of(withTab), filePath)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DataStorage.saveUsers(List.of(withNewLine), filePath)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> DataStorage.saveUsers(List.of(withCarriageReturn), filePath)
        );
    }

    // Test that saving leaves no temporary files behind
    @Test
    void saveLeavesNoTempFiles() throws Exception {
        Path filePath = tempDir.resolve("users.txt");

        DataStorage.saveUsers(List.of(new User(
                "Chris Evans",
                "chris@example.com",
                "0412345678",
                "U001",
                "chris",
                "hash",
                Role.USER
        )), filePath);

        try (var files = Files.list(tempDir)) {
            assertEquals(List.of(filePath), files.toList());
        }
    }

    // Test that error messages include the correct line number
    @Test
    void errorMessageIncludesLineNumber() throws Exception {
        Path filePath = tempDir.resolve("users.txt");

        Files.writeString(
                filePath,
                "U001\tChris Evans\tchris@example.com\t0412345678\tchris\thash\tUSER\n"
                        + "broken line\n"
        );

        IOException ex = assertThrows(
                IOException.class,
                () -> DataStorage.loadUsers(filePath)
        );

        assertTrue(ex.getMessage().contains("line 2"));
    }

    // =========================
    // B4: Upload/Download Statistics
    // =========================

    @Test
    void saveAndLoadDownloadCount() throws Exception {
        Path filePath = tempDir.resolve("scrolls.txt");

        Scroll scroll = new Scroll(
                "S001",
                "Sample Scroll",
                "U001",
                LocalDate.of(2026, 10, 15),
                Path.of("scrolls/notes.txt")
        );

        // Simulate three successful downloads.
        scroll.incrementDownloadCount();
        scroll.incrementDownloadCount();
        scroll.incrementDownloadCount();

        assertEquals(3, scroll.getDownloadCount());

        // Save statistics to disk.
        DataStorage.saveScrolls(List.of(scroll), filePath);

        // Simulate an application restart by loading from disk.
        List<Scroll> loadedScrolls =
                DataStorage.loadScrolls(filePath);

        assertEquals(1, loadedScrolls.size());
        assertEquals(3, loadedScrolls.get(0).getDownloadCount());
        assertEquals(1, loadedScrolls.get(0).getUploadCount());
    }

    @Test
    void loadsLegacyScrollWithoutDownloadCount() throws Exception {
        Path filePath = tempDir.resolve("scrolls.txt");

        // Old storage format contains only five fields.
        Files.writeString(
                filePath,
                "S001\tSample Scroll\tU001\t2026-10-15\tscrolls/notes.txt\n"
        );

        List<Scroll> loadedScrolls =
                DataStorage.loadScrolls(filePath);

        assertEquals(1, loadedScrolls.size());
        assertEquals("S001", loadedScrolls.get(0).getId());

        // Old scrolls start with zero recorded downloads.
        assertEquals(0, loadedScrolls.get(0).getDownloadCount());
        assertEquals(1, loadedScrolls.get(0).getUploadCount());
    }

    @Test
    void rejectsInvalidDownloadCount() throws Exception {
        Path filePath = tempDir.resolve("scrolls.txt");

        // Download count must be a valid integer.
        Files.writeString(
                filePath,
                "S001\tSample Scroll\tU001\t2026-10-15\tscrolls/notes.txt\tabc\n"
        );

        IOException ex = assertThrows(
                IOException.class,
                () -> DataStorage.loadScrolls(filePath)
        );

        assertTrue(ex.getMessage().contains("line 1"));
    }

    @Test
    void rejectsNegativeDownloadCount() throws Exception {
        Path filePath = tempDir.resolve("scrolls.txt");

        // Negative download counts must not be accepted.
        Files.writeString(
                filePath,
                "S001\tSample Scroll\tU001\t2026-10-15\tscrolls/notes.txt\t-1\n"
        );

        IOException ex = assertThrows(
                IOException.class,
                () -> DataStorage.loadScrolls(filePath)
        );

        assertTrue(ex.getMessage().contains("line 1"));
    }
}
