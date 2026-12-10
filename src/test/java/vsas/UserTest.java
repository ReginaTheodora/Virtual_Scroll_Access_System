package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void storesAllFields() {
        User user = new User("Alice Smith", "alice@email.com", "0412345678", "U1", "alice", "hashed", Role.ADMIN);

        assertEquals("Alice Smith", user.getFullName());
        assertEquals("alice@email.com", user.getEmail());
        assertEquals("0412345678", user.getPhone());
        assertEquals("U1", user.getId());
        assertEquals("alice", user.getUsername());
        assertEquals("hashed", user.getPasswordHash());
        assertEquals(Role.ADMIN, user.getRole());
    }

    @Test
    void registeredUserConstructorGivesUserRole() {
        User user = new User("Alice Smith", "alice@email.com", "0412345678", "U1", "alice", "hashed");

        assertEquals(Role.USER, user.getRole());
    }

    @Test
    void guestCanHaveNoPassword() {
        User guest = new User("Guest", "", "", "G1", "guest", null, Role.GUEST);

        assertNull(guest.getPasswordHash());
    }

    @Test
    void requiredFieldsCannotBeNull() {
        assertThrows(NullPointerException.class, () -> new User("A", "", "", null, "alice", "h", Role.USER));
        assertThrows(NullPointerException.class, () -> new User("A", "", "", "U1", null, "h", Role.USER));
        assertThrows(NullPointerException.class, () -> new User("A", "", "", "U1", "alice", "h", null));
    }
}
