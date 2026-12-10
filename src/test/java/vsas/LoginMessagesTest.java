package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class LoginMessagesTest {

    @Test
    void bothMissing() {
        assertEquals(Optional.of(LoginMessages.MISSING_BOTH), LoginMessages.missingFields("", ""));
        assertEquals(Optional.of(LoginMessages.MISSING_BOTH), LoginMessages.missingFields(null, null));
        assertEquals(Optional.of(LoginMessages.MISSING_BOTH), LoginMessages.missingFields("   ", ""));
    }

    @Test
    void userIdMissing() {
        assertEquals(Optional.of(LoginMessages.MISSING_USER_ID), LoginMessages.missingFields("", "secret"));
        assertEquals(Optional.of(LoginMessages.MISSING_USER_ID), LoginMessages.missingFields("  ", "secret"));
    }

    @Test
    void passwordMissing() {
        assertEquals(Optional.of(LoginMessages.MISSING_PASSWORD), LoginMessages.missingFields("U1", ""));
        assertEquals(Optional.of(LoginMessages.MISSING_PASSWORD), LoginMessages.missingFields("U1", null));
    }

    @Test
    void spacesCanBeAPassword() {
        assertTrue(LoginMessages.missingFields("U1", "   ").isEmpty());
    }

    @Test
    void nothingMissing() {
        assertTrue(LoginMessages.missingFields("U1", "secret").isEmpty());
    }

    @Test
    void messagesAreAsAgreed() {
        assertEquals("Please enter your user ID and password.", LoginMessages.MISSING_BOTH);
        assertEquals("Please enter your user ID.", LoginMessages.MISSING_USER_ID);
        assertEquals("Please enter your password.", LoginMessages.MISSING_PASSWORD);
        assertEquals("Invalid user ID or password.", LoginMessages.INVALID_CREDENTIALS);
    }
}
