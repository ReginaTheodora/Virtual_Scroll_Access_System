package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScrollDeleteServiceTest {

    private static final User ALICE = new User("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h", Role.USER);
    private static final User BOB = new User("Bob Jones", "bob@email.com", "+61412345679", "U2", "bob", "h", Role.USER);
    private static final User ADMIN = new User("Administrator", "", "", "admin", "admin", "h", Role.ADMIN);
    private static final User GUEST = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);

    @TempDir
    Path tempDir;

    private ScrollManager scrolls;
    private ScrollDeleteService service;
    private List<Scroll> deleted;

    @BeforeEach
    void setUp() {
        scrolls = new ScrollManager();
        service = new ScrollDeleteService(scrolls);
        deleted = new ArrayList<>();
        service.setOnDeleteSuccess(deleted::add);
    }

    /** Stores a file in the temp folder and adds a scroll for it, as an upload would. */
    private Scroll addScroll(String id, String name, User uploader) throws IOException {
        Path stored = Files.writeString(tempDir.resolve(id + ".txt"), "content of " + id);
        Scroll scroll = new Scroll(id, name, uploader.getId(), LocalDate.of(2026, 10, 12), stored);
        scrolls.addScroll(scroll);
        return scroll;
    }

    // --- successful deletion ---

    @Test
    void uploaderCanDeleteTheirScroll() throws IOException {
        Scroll fireball = addScroll("S1", "Fireball", ALICE);

        Scroll result = service.delete(ALICE, "S1");

        assertEquals(fireball, result);
        assertFalse(Files.exists(fireball.getStoredFile()));
        assertTrue(scrolls.findById("S1").isEmpty());
        assertEquals(List.of(fireball), deleted);
    }

    @Test
    void deletesOnlyTheChosenScroll() throws IOException {
        addScroll("S1", "Fireball", ALICE);
        Scroll iceWall = addScroll("S2", "Ice Wall", ALICE);

        service.delete(ALICE, "S1");

        assertEquals(List.of(iceWall), scrolls.getScrolls());
        assertTrue(Files.exists(iceWall.getStoredFile()));
    }

    @Test
    void idIsMatchedIgnoringCaseAndSpaces() throws IOException {
        addScroll("S1", "Fireball", ALICE);

        service.delete(ALICE, "  s1 ");

        assertTrue(scrolls.getScrolls().isEmpty());
    }

    @Test
    void stillRemovesEntryWhenFileIsAlreadyMissing() throws IOException {
        Scroll fireball = addScroll("S1", "Fireball", ALICE);
        Files.delete(fireball.getStoredFile());

        service.delete(ALICE, "S1");

        assertTrue(scrolls.getScrolls().isEmpty());
        assertEquals(1, deleted.size());
    }

    // --- unauthorised attempts ---

    @Test
    void otherUserCannotDeleteScroll() throws IOException {
        Scroll fireball = addScroll("S1", "Fireball", ALICE);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> service.delete(BOB, "S1"));

        assertEquals(ScrollDeleteService.NOT_OWNER_MESSAGE, e.getMessage());
        assertTrue(Files.exists(fireball.getStoredFile()));
        assertEquals(1, scrolls.getScrolls().size());
        assertTrue(deleted.isEmpty());
    }

    @Test
    void adminCannotDeleteOtherUsersScroll() throws IOException {
        Scroll fireball = addScroll("S1", "Fireball", ALICE);

        assertThrows(IllegalStateException.class, () -> service.delete(ADMIN, "S1"));

        assertTrue(Files.exists(fireball.getStoredFile()));
        assertEquals(1, scrolls.getScrolls().size());
    }

    @Test
    void guestCannotDeleteScroll() throws IOException {
        Scroll fireball = addScroll("S1", "Fireball", ALICE);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> service.delete(GUEST, "S1"));

        assertEquals(ScrollDeleteService.GUEST_MESSAGE, e.getMessage());
        assertTrue(Files.exists(fireball.getStoredFile()));
        assertEquals(1, scrolls.getScrolls().size());
    }

    @Test
    void noLoggedInUserCannotDeleteScroll() throws IOException {
        addScroll("S1", "Fireball", ALICE);

        assertThrows(IllegalStateException.class, () -> service.delete(null, "S1"));
        assertEquals(1, scrolls.getScrolls().size());
    }

    // --- bad IDs ---

    @Test
    void unknownIdIsRejectedWithClearMessage() throws IOException {
        addScroll("S1", "Fireball", ALICE);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.delete(ALICE, "S9"));

        assertEquals("No scroll found with ID: S9", e.getMessage());
        assertEquals(1, scrolls.getScrolls().size());
    }

    @Test
    void blankOrNullIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.delete(ALICE, "  "));
        assertThrows(IllegalArgumentException.class, () -> service.delete(ALICE, null));
    }

    // --- checking without deleting (used for the GUI confirmation) ---

    @Test
    void findDeletableScrollChecksButDeletesNothing() throws IOException {
        Scroll fireball = addScroll("S1", "Fireball", ALICE);

        assertEquals(fireball, service.findDeletableScroll(ALICE, "S1"));

        assertTrue(Files.exists(fireball.getStoredFile()));
        assertEquals(1, scrolls.getScrolls().size());
        assertTrue(deleted.isEmpty());
        assertThrows(IllegalStateException.class, () -> service.findDeletableScroll(BOB, "S1"));
    }

    // --- failures leave everything unchanged ---

    @Test
    void fileDeleteFailureKeepsScrollInList() throws IOException {
        // A folder that isn't empty can't be deleted, so deleting it throws an IOException
        Path folder = Files.createDirectory(tempDir.resolve("S1.txt"));
        Files.writeString(folder.resolve("inside.txt"), "x");
        scrolls.addScroll(new Scroll("S1", "Fireball", "U1", LocalDate.of(2026, 10, 12), folder));

        assertThrows(IOException.class, () -> service.delete(ALICE, "S1"));

        assertEquals(1, scrolls.getScrolls().size());
        assertTrue(deleted.isEmpty());
    }

    // --- persistence ---

    @Test
    void deletedScrollIsGoneAfterSavingAndReloading() throws IOException {
        Path scrollsFile = tempDir.resolve("scrolls.txt");
        addScroll("S1", "Fireball", ALICE);
        addScroll("S2", "Ice Wall", BOB);
        DataStorage.saveScrolls(scrolls.getScrolls(), scrollsFile);
        service.setOnDeleteSuccess(scroll -> {
            try {
                DataStorage.saveScrolls(scrolls.getScrolls(), scrollsFile);   // same as GuiLauncher does
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        service.delete(ALICE, "S1");

        List<Scroll> reloaded = DataStorage.loadScrolls(scrollsFile);
        assertEquals(1, reloaded.size());
        assertEquals("S2", reloaded.get(0).getId());
        assertFalse(Files.exists(tempDir.resolve("S1.txt")));
        assertTrue(Files.exists(tempDir.resolve("S2.txt")));
    }

    // --- setup ---

    @Test
    void rejectsNullArguments() {
        assertThrows(NullPointerException.class, () -> new ScrollDeleteService(null));
        assertThrows(NullPointerException.class, () -> service.setOnDeleteSuccess(null));
    }
}
