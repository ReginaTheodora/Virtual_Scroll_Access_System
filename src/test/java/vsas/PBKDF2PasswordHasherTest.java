package vsas;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Base64;

public class PBKDF2PasswordHasherTest {

    PBKDF2PasswordHasher hasher = new PBKDF2PasswordHasher();

    @Test
    void passwordShouldBeHashed() {
        String result = hasher.hash("hello123");

        assertNotEquals("hello123", result);
    }

    @Test
    void correctPasswordShouldMatch() {
        String result = hasher.hash("hello123");

        assertTrue(hasher.matches("hello123", result));
    }

    @Test
    void wrongPasswordShouldNotMatch() {
        String result = hasher.hash("hello123");

        assertFalse(hasher.matches("wrong123", result));
    }

    @Test
    void samePasswordShouldHaveDifferentHashes() {
        String first = hasher.hash("hello123");
        String second = hasher.hash("hello123");

        assertNotEquals(first, second);
    }

    @Test
    void invalidHashShouldNotMatch() {
        assertFalse(hasher.matches("hello123", "invalidHash"));
    }

    @Test
    void nullPasswordShouldBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> hasher.hash(null));
    }

    @Test
    void emptyPasswordShouldBeRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> hasher.hash(""));
    }

    @Test
    void nullInputShouldNotMatch() {
        assertFalse(hasher.matches(null, "invalidHash"));
        assertFalse(hasher.matches("hello123", null));
    }

    @Test
    void invalidHashFormatShouldNotMatch() {
        assertFalse(hasher.matches("hello123", "abc:def"));
        assertFalse(hasher.matches("hello123", "abc:def:ghi"));
    }

    @Test
    void invalidSaltLengthShouldNotMatch() {
        String salt = Base64.getEncoder()
                .encodeToString(new byte[8]);

        String hash = Base64.getEncoder()
                .encodeToString(new byte[32]);

        assertFalse(hasher.matches("hello123", salt + ":" + hash));
    }

    @Test
    void invalidHashLengthShouldNotMatch() {
        String salt = Base64.getEncoder()
                .encodeToString(new byte[16]);

        String hash = Base64.getEncoder()
                .encodeToString(new byte[8]);

        assertFalse(hasher.matches("hello123", salt + ":" + hash));
    }

    @Test
    void invalidBase64ShouldNotMatch() {
        assertFalse(hasher.matches("hello123", "!!!:!!!"));
    }

}

