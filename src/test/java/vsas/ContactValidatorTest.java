package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** IMP-7: full name rules. (Email and phone are covered in UserManagerTest.) */
class ContactValidatorTest {

    // --- valid names ---

    @ParameterizedTest
    @ValueSource(strings = {"Alice Smith", "José", "Mary-Jane O'Neil", "Zoë", "Nguyễn Văn An", "D’Arcy", "Al"})
    void acceptsValidNames(String name) {
        assertEquals(name, ContactValidator.validateFullName(name));
    }

    @Test
    void acceptsDecomposedAccents() {
        String decomposed = "José";   // "José" typed as e + combining accent
        assertEquals(decomposed, ContactValidator.validateFullName(decomposed));
    }

    @Test
    void trimsAndCollapsesSpaces() {
        assertEquals("Alice Smith", ContactValidator.validateFullName("   Alice    Smith  "));
        assertEquals("Mary Jane", ContactValidator.validateFullName("Mary\t \tJane"));
    }

    @Test
    void acceptsExactlyFiftyCharacters() {
        String fifty = "A".repeat(25) + " " + "B".repeat(24);

        assertEquals(50, fifty.length());
        assertEquals(fifty, ContactValidator.validateFullName(fifty));
    }

    @Test
    void lengthIsMeasuredAfterTidyingSpaces() {
        String padded = "  " + "A".repeat(25) + "      " + "B".repeat(24) + "  ";   // 50 once tidied

        assertEquals(50, ContactValidator.validateFullName(padded).length());
    }

    // --- invalid names ---

    @Test
    void rejectsBlank() {
        assertMessage(ContactValidator.FULL_NAME_REQUIRED, "");
        assertMessage(ContactValidator.FULL_NAME_REQUIRED, "   ");
        assertMessage(ContactValidator.FULL_NAME_REQUIRED, null);
    }

    @Test
    void rejectsSingleLetter() {
        assertMessage(ContactValidator.FULL_NAME_TOO_SHORT, "A");
        assertMessage(ContactValidator.FULL_NAME_TOO_SHORT, "A-");
        assertMessage(ContactValidator.FULL_NAME_TOO_SHORT, "' -");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Alice2", "Alice@Smith", "Alice_Smith", "Alice.Smith", "Ali😀ce", "<script>"})
    void rejectsOtherCharacters(String name) {
        assertMessage(ContactValidator.FULL_NAME_CHARACTERS_MESSAGE, name);
    }

    @Test
    void rejectsFiftyOneOrMoreCharacters() {
        assertMessage(ContactValidator.FULL_NAME_TOO_LONG, "A".repeat(51));
        assertMessage(ContactValidator.FULL_NAME_TOO_LONG, "A".repeat(30) + " " + "B".repeat(30));
    }

    @Test
    void charactersMessageIsAsAgreed() {
        assertEquals("Full name can only contain letters, spaces, hyphens and apostrophes.",
                ContactValidator.FULL_NAME_CHARACTERS_MESSAGE);
    }

    // --- never applied when loading saved users ---

    @Test
    void savedUsersWithOldStyleNamesStillLoad(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("users.txt");
        User old = new User("A", "a@b.com", "+61412345678", "U1", "a", "h", Role.USER);
        DataStorage.saveUsers(List.of(old), file);

        assertEquals("A", DataStorage.loadUsers(file).get(0).getFullName());
    }

    private static void assertMessage(String expected, String name) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ContactValidator.validateFullName(name));
        assertEquals(expected, e.getMessage());
    }
}
