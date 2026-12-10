
package vsas;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class A4PersistenceTest {

    @TempDir
    Path tempDir;

    private final PasswordHasher hasher =
            new PBKDF2PasswordHasher();

    private User createUser(UserManager manager) {
        return manager.registerUser(
                "Alice Smith",
                "alice@example.com",
                "+61412345678",
                "U001",
                "alice",
                hasher.hash("oldPassword123")
        );
    }

    @Test
    void updatedProfileShouldPersistAfterReload()
            throws IOException {

        Path usersFile = tempDir.resolve("users.txt");

        UserManager manager = new UserManager();
        User user = createUser(manager);

        DataStorage.saveUsers(manager.getUsers(), usersFile);

        manager.updateProfile(
                user,
                "Alice Johnson",
                "johnson@example.com",
                "+61498765432"
        );

        DataStorage.saveUsers(manager.getUsers(), usersFile);

        List<User> reloadedUsers =
                DataStorage.loadUsers(usersFile);

        assertEquals(1, reloadedUsers.size());

        User restored = reloadedUsers.get(0);

        assertEquals("Alice Johnson", restored.getFullName());
        assertEquals("johnson@example.com", restored.getEmail());
        assertEquals("+61498765432", restored.getPhone());

        assertEquals("U001", restored.getId());
        assertEquals("alice", restored.getUsername());
        assertEquals(Role.USER, restored.getRole());
    }

    @Test
    void changedPasswordShouldPersistAfterReload()
            throws IOException {

        Path usersFile = tempDir.resolve("users.txt");

        UserManager manager = new UserManager();
        User user = createUser(manager);

        manager.changePassword(
                user,
                "oldPassword123",
                "newPassword456",
                hasher
        );

        DataStorage.saveUsers(manager.getUsers(), usersFile);

        List<User> reloadedUsers =
                DataStorage.loadUsers(usersFile);

        assertEquals(1, reloadedUsers.size());

        User restored = reloadedUsers.get(0);

        assertTrue(
                hasher.matches(
                        "newPassword456",
                        restored.getPasswordHash()
                )
        );

        assertFalse(
                hasher.matches(
                        "oldPassword123",
                        restored.getPasswordHash()
                )
        );

        assertNotEquals(
                "newPassword456",
                restored.getPasswordHash()
        );
    }

    @Test
    void reloadedUserShouldLoginWithNewPassword()
            throws IOException {

        Path usersFile = tempDir.resolve("users.txt");

        UserManager originalManager = new UserManager();
        User user = createUser(originalManager);

        originalManager.changePassword(
                user,
                "oldPassword123",
                "newPassword456",
                hasher
        );

        DataStorage.saveUsers(
                originalManager.getUsers(),
                usersFile
        );

        // Simulate restarting the application.
        UserManager restartedManager = new UserManager();

        for (User restored : DataStorage.loadUsers(usersFile)) {
            restartedManager.addUser(restored);
        }

        assertTrue(
                restartedManager.loginUser(
                        "U001",
                        "newPassword456",
                        hasher
                ).isPresent()
        );

        assertTrue(
                restartedManager.loginUser(
                        "U001",
                        "oldPassword123",
                        hasher
                ).isEmpty()
        );
    }

    @Test
    void invalidProfileShouldNotOverwriteSavedData()
            throws IOException {

        Path usersFile = tempDir.resolve("users.txt");

        UserManager manager = new UserManager();
        User user = createUser(manager);

        DataStorage.saveUsers(manager.getUsers(), usersFile);

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.updateProfile(
                        user,
                        "Changed Name",
                        "invalid-email",
                        "+61498765432"
                )
        );

        User restored =
                DataStorage.loadUsers(usersFile).get(0);

        assertEquals("Alice Smith", restored.getFullName());
        assertEquals("alice@example.com", restored.getEmail());
        assertEquals("+61412345678", restored.getPhone());
    }

    @Test
    void incorrectPasswordShouldNotOverwriteSavedHash()
            throws IOException {

        Path usersFile = tempDir.resolve("users.txt");

        UserManager manager = new UserManager();
        User user = createUser(manager);

        String originalHash = user.getPasswordHash();

        DataStorage.saveUsers(manager.getUsers(), usersFile);

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.changePassword(
                        user,
                        "incorrectPassword",
                        "newPassword456",
                        hasher
                )
        );

        User restored =
                DataStorage.loadUsers(usersFile).get(0);

        assertEquals(
                originalHash,
                restored.getPasswordHash()
        );

        assertTrue(
                hasher.matches(
                        "oldPassword123",
                        restored.getPasswordHash()
                )
        );
    }

    @Test
    void profileAndPasswordChangesShouldPersistTogether()
            throws IOException {

        Path usersFile = tempDir.resolve("users.txt");

        UserManager manager = new UserManager();
        User user = createUser(manager);

        manager.updateProfile(
                user,
                "Alice Johnson",
                "johnson@example.com",
                "+61498765432"
        );

        manager.changePassword(
                user,
                "oldPassword123",
                "newPassword456",
                hasher
        );

        DataStorage.saveUsers(manager.getUsers(), usersFile);

        User restored =
                DataStorage.loadUsers(usersFile).get(0);

        assertEquals("Alice Johnson", restored.getFullName());
        assertEquals("johnson@example.com", restored.getEmail());
        assertEquals("+61498765432", restored.getPhone());

        assertTrue(
                hasher.matches(
                        "newPassword456",
                        restored.getPasswordHash()
                )
        );
    }
}