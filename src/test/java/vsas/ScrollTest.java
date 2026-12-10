package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ScrollTest {

    private static final LocalDate DATE = LocalDate.of(2026, 10, 12);
    private static final Path FILE = Path.of("data/scrolls/S1.txt");

    @Test
    void storesAllFields() {
        Scroll scroll = new Scroll("S1", "Fireball", "U1", DATE, FILE);

        assertEquals("S1", scroll.getId());
        assertEquals("Fireball", scroll.getName());
        assertEquals("U1", scroll.getUploaderId());
        assertEquals(DATE, scroll.getUploadDate());
        assertEquals(FILE, scroll.getStoredFile());
    }

    @Test
    void fieldsCannotBeNull() {
        assertThrows(NullPointerException.class, () -> new Scroll(null, "n", "U1", DATE, FILE));
        assertThrows(NullPointerException.class, () -> new Scroll("S1", null, "U1", DATE, FILE));
        assertThrows(NullPointerException.class, () -> new Scroll("S1", "n", null, DATE, FILE));
        assertThrows(NullPointerException.class, () -> new Scroll("S1", "n", "U1", null, FILE));
        assertThrows(NullPointerException.class, () -> new Scroll("S1", "n", "U1", DATE, null));
    }
}
