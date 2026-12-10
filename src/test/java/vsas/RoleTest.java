package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoleTest {

    @Test
    void displayNamesMatchUserTypes() {
        assertEquals("Guest", Role.GUEST.getDisplayName());
        assertEquals("User", Role.USER.getDisplayName());
        assertEquals("Admin", Role.ADMIN.getDisplayName());
    }

    @Test
    void onlyAdminIsAdmin() {
        assertTrue(Role.ADMIN.isAdmin());
        assertFalse(Role.USER.isAdmin());
        assertFalse(Role.GUEST.isAdmin());
    }

    @Test
    void onlyGuestIsGuest() {
        assertTrue(Role.GUEST.isGuest());
        assertFalse(Role.USER.isGuest());
        assertFalse(Role.ADMIN.isGuest());
    }
}
