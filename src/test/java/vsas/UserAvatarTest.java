package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** IMP-6: choosing and changing an avatar. */
class UserAvatarTest {

    @Test
    void newUsersHaveTheDefaultAvatar() {
        User user = new User("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");

        assertEquals(Avatar.DEFAULT, user.getAvatar());
    }

    @Test
    void registeredUserCanChangeAvatar() {
        UserManager users = new UserManager();
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");

        users.updateAvatar(alice, Avatar.PURPLE_DIAMOND);

        assertEquals(Avatar.PURPLE_DIAMOND, alice.getAvatar());
    }

    @Test
    void avatarCannotBeNull() {
        UserManager users = new UserManager();
        User alice = users.registerUser("Alice Smith", "alice@email.com", "+61412345678", "U1", "alice", "h");

        assertThrows(NullPointerException.class, () -> users.updateAvatar(alice, null));
        assertEquals(Avatar.DEFAULT, alice.getAvatar());
    }

    @Test
    void onlyRegisteredUsersCanChangeAvatar() {
        UserManager users = new UserManager();
        User admin = new User("Administrator", "", "", "admin", "admin", "h", Role.ADMIN);
        users.addUser(admin);
        User stranger = new User("Bob Jones", "bob@email.com", "+61412345679", "U2", "bob", "h");   // not in the manager

        assertThrows(IllegalArgumentException.class, () -> users.updateAvatar(admin, Avatar.BLUE_CIRCLE));
        assertThrows(IllegalArgumentException.class, () -> users.updateAvatar(stranger, Avatar.BLUE_CIRCLE));
        assertThrows(IllegalArgumentException.class, () -> users.updateAvatar(null, Avatar.BLUE_CIRCLE));
        assertEquals(Avatar.DEFAULT, admin.getAvatar());
    }
}
