package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Scanner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UploadScrollCommandTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-10-12T10:00:00Z"), ZoneOffset.UTC);
    private static final User ALICE = new User("Alice Smith", "alice@email.com", "0412345678", "U1", "alice", "h", Role.USER);

    @TempDir
    Path tempDir;

    private ScrollManager scrolls;
    private UploadScrollCommand command;
    private ByteArrayOutputStream output;

    @BeforeEach
    void setUp() {
        scrolls = new ScrollManager();
        command = new UploadScrollCommand(new ScrollUploadService(scrolls, tempDir.resolve("scrolls"), FIXED_CLOCK));
        output = new ByteArrayOutputStream();
    }

    /** Runs the command as if the user typed the given lines. */
    private boolean runWithInput(User user, String... lines) {
        Scanner in = new Scanner(String.join("\n", lines) + "\n");
        return command.run(in, new PrintStream(output), user);
    }

    @Test
    void uploadsScrollFromTypedInput() throws IOException {
        Path source = Files.writeString(tempDir.resolve("fire.txt"), "Ignis!");

        assertTrue(runWithInput(ALICE, "S1", "Fireball", source.toString()));

        assertEquals(1, scrolls.getScrolls().size());
        String printed = output.toString();
        assertTrue(printed.contains("Scroll ID: "));
        assertTrue(printed.contains("Scroll name: "));
        assertTrue(printed.contains("Uploaded scroll 'Fireball' with ID S1."));
    }

    @Test
    void showsReasonWhenUploadIsRejected() {
        assertFalse(runWithInput(ALICE, "S1", "Fireball", tempDir.resolve("missing.txt").toString()));

        assertTrue(output.toString().contains("Upload failed: File not found"));
        assertTrue(scrolls.getScrolls().isEmpty());
    }

    @Test
    void showsMessageWhenFileCannotBeSaved() throws IOException {
        Path blocked = Files.writeString(tempDir.resolve("blocked"), "not a folder");
        command = new UploadScrollCommand(new ScrollUploadService(scrolls, blocked, FIXED_CLOCK));
        Path source = Files.writeString(tempDir.resolve("fire.txt"), "x");

        assertFalse(runWithInput(ALICE, "S1", "Fireball", source.toString()));

        assertTrue(output.toString().contains("Upload failed: could not save the file."));
    }

    @Test
    void guestIsTurnedAwayBeforeAnyQuestions() {
        User guest = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);

        assertFalse(runWithInput(guest));

        assertEquals(ScrollUploadService.GUEST_MESSAGE, output.toString().trim());
        assertTrue(scrolls.getScrolls().isEmpty());
    }

    @Test
    void noLoggedInUserIsTreatedAsGuest() {
        assertFalse(runWithInput(null));

        assertEquals(ScrollUploadService.GUEST_MESSAGE, output.toString().trim());
    }

    @Test
    void constructorRejectsNull() {
        assertThrows(NullPointerException.class, () -> new UploadScrollCommand(null));
    }
}
