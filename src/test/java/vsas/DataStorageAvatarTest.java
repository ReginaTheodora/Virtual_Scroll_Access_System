package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** IMP-6: avatars are saved as an 8th column, and older 7-column files still load. */
class DataStorageAvatarTest {

    @TempDir
    Path tempDir;

    private static final String OLD_LINE =
            "U1\tAlice Smith\talice@email.com\t+61412345678\talice\thash1\tUSER";

    @Test
    void savesAvatarAsTheLastColumn() throws IOException {
        UserManager users = new UserManager();
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "hash1");
        users.updateAvatar(alice, Avatar.GREEN_SQUARE);
        Path file = tempDir.resolve("users.txt");

        DataStorage.saveUsers(users.getUsers(), file);

        assertEquals(OLD_LINE + "\tGREEN_SQUARE", Files.readString(file).strip());
    }

    @Test
    void avatarSurvivesSaveAndReload() throws IOException {
        UserManager users = new UserManager();
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "hash1");
        User bob = users.registerUser("Bob Jones", "bob@email.com", "+61412345679", "U2", "bob", "hash2");
        users.updateAvatar(alice, Avatar.ORANGE_TRIANGLE);
        Path file = tempDir.resolve("users.txt");

        DataStorage.saveUsers(users.getUsers(), file);
        List<User> reloaded = DataStorage.loadUsers(file);

        assertEquals(Avatar.ORANGE_TRIANGLE, reloaded.get(0).getAvatar());
        assertEquals(Avatar.DEFAULT, reloaded.get(1).getAvatar());
        assertEquals(bob.getUsername(), reloaded.get(1).getUsername());
    }

    @Test
    void oldFilesWithoutAvatarStillLoadWithDefault() throws IOException {
        Path file = Files.writeString(tempDir.resolve("users.txt"), OLD_LINE + "\n");

        List<User> loaded = DataStorage.loadUsers(file);

        assertEquals(1, loaded.size());
        assertEquals("alice", loaded.get(0).getUsername());
        assertEquals(Avatar.DEFAULT, loaded.get(0).getAvatar());
    }

    @Test
    void oldAndNewLinesCanBeMixed() throws IOException {
        String newLine = "U2\tBob Jones\tbob@email.com\t+61412345679\tbob\thash2\tUSER\tBLUE_CIRCLE";
        Path file = Files.writeString(tempDir.resolve("users.txt"), OLD_LINE + "\n" + newLine + "\n");

        List<User> loaded = DataStorage.loadUsers(file);

        assertEquals(Avatar.DEFAULT, loaded.get(0).getAvatar());
        assertEquals(Avatar.BLUE_CIRCLE, loaded.get(1).getAvatar());
    }

    @Test
    void unknownOrBlankAvatarLoadsAsDefault() throws IOException {
        Path file = Files.writeString(tempDir.resolve("users.txt"),
                OLD_LINE + "\tRAINBOW_STAR\n" + OLD_LINE.replace("U1", "U2") + "\t\n");

        List<User> loaded = DataStorage.loadUsers(file);

        assertEquals(Avatar.DEFAULT, loaded.get(0).getAvatar());
        assertEquals(Avatar.DEFAULT, loaded.get(1).getAvatar());
    }

    @Test
    void wrongNumberOfColumnsIsStillRejected() throws IOException {
        Path tooFew = Files.writeString(tempDir.resolve("few.txt"), "U1\tAlice\tUSER\n");
        Path tooMany = Files.writeString(tempDir.resolve("many.txt"), OLD_LINE + "\tBLUE_CIRCLE\textra\n");

        IOException e = assertThrows(IOException.class, () -> DataStorage.loadUsers(tooFew));
        assertTrue(e.getMessage().contains("expected 7 or 8 fields but found 3"));
        assertThrows(IOException.class, () -> DataStorage.loadUsers(tooMany));
    }
}
