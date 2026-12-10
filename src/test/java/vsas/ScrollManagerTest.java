package vsas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ScrollManagerTest {

    private ScrollManager manager;

    @BeforeEach
    void setUp() {
        manager = new ScrollManager();
    }

    private static Scroll scroll(String id, String name) {
        return new Scroll(id, name, "U1", LocalDate.of(2026, 10, 12), Path.of(id + ".txt"));
    }

    @Test
    void startsEmpty() {
        assertTrue(manager.getScrolls().isEmpty());
    }

    @Test
    void addedScrollCanBeFoundByIdAndName() {
        Scroll fireball = scroll("S1", "Fireball");
        manager.addScroll(fireball);

        assertEquals(fireball, manager.findById("S1").orElseThrow());
        assertEquals(fireball, manager.findByName("Fireball").orElseThrow());
        assertEquals(1, manager.getScrolls().size());
    }

    @Test
    void lookupsIgnoreCase() {
        manager.addScroll(scroll("S1", "Fireball"));

        assertTrue(manager.isIdTaken("s1"));
        assertTrue(manager.isNameTaken("FIREBALL"));
        assertFalse(manager.isIdTaken("S2"));
        assertFalse(manager.isNameTaken("Ice Wall"));
    }

    @Test
    void rejectsDuplicateId() {
        manager.addScroll(scroll("S1", "Fireball"));

        assertThrows(IllegalArgumentException.class, () -> manager.addScroll(scroll("s1", "Ice Wall")));
        assertEquals(1, manager.getScrolls().size());
    }

    @Test
    void rejectsDuplicateName() {
        manager.addScroll(scroll("S1", "Fireball"));

        assertThrows(IllegalArgumentException.class, () -> manager.addScroll(scroll("S2", "fireball")));
        assertEquals(1, manager.getScrolls().size());
    }

    @Test
    void cannotAddNullScroll() {
        assertThrows(NullPointerException.class, () -> manager.addScroll(null));
    }

    @Test
    void removeScrollRemovesOnlyThatScroll() {
        manager.addScroll(scroll("S1", "Fireball"));
        manager.addScroll(scroll("S2", "Ice Wall"));

        assertTrue(manager.removeScroll("s1"));

        assertFalse(manager.isIdTaken("S1"));
        assertTrue(manager.isIdTaken("S2"));
        assertEquals(1, manager.getScrolls().size());
    }

    @Test
    void removeScrollReturnsFalseWhenNotFound() {
        manager.addScroll(scroll("S1", "Fireball"));

        assertFalse(manager.removeScroll("S9"));
        assertFalse(manager.removeScroll(null));
        assertEquals(1, manager.getScrolls().size());
    }

    @Test
    void removedNameAndIdCanBeReused() {
        manager.addScroll(scroll("S1", "Fireball"));
        manager.removeScroll("S1");

        manager.addScroll(scroll("S1", "Fireball"));

        assertEquals(1, manager.getScrolls().size());
    }

    @Test
    void scrollListCannotBeChangedFromOutside() {
        assertThrows(UnsupportedOperationException.class,
                () -> manager.getScrolls().add(scroll("S1", "Fireball")));
    }

    // Test that a scroll can be renamed and stays in the same position
    @Test
    void replaceScrollUpdatesNameAndKeepsPosition() {
        
        manager.addScroll(scroll("S1", "First"));
        manager.addScroll(scroll("S2", "Second"));

        manager.replaceScroll(scroll("S1", "First Renamed"));

        assertEquals("First Renamed", manager.getScrolls().get(0).getName());
        assertEquals("S2", manager.getScrolls().get(1).getId());
        assertEquals(2, manager.getScrolls().size());
    }

    // Test that keeping the same name is allowed (e.g. only the file changed)
    @Test
    void replaceScrollAllowsKeepingSameName() {
        
        manager.addScroll(scroll("S1", "First"));

        manager.replaceScroll(scroll("S1", "first"));

        assertEquals("first", manager.getScrolls().get(0).getName());
    }

    // Test that a scroll can't take a name used by another scroll
    @Test
    void replaceScrollRejectsNameUsedByAnotherScroll() {
        
        manager.addScroll(scroll("S1", "First"));
        manager.addScroll(scroll("S2", "Second"));

        assertThrows(IllegalArgumentException.class,
            () -> manager.replaceScroll(scroll("S1", "Second")));
        assertEquals("First", manager.getScrolls().get(0).getName());
    }

    // Test that replacing a scroll that doesn't exist is rejected
    @Test
    void replaceScrollRejectsUnknownId() {
        
        manager.addScroll(scroll("S1", "First"));

        assertThrows(IllegalArgumentException.class,
            () -> manager.replaceScroll(scroll("S9", "Ghost")));
    }

    // Test that null is rejected
    @Test
    void replaceScrollRejectsNull() {
        
        assertThrows(NullPointerException.class, () -> manager.replaceScroll(null));
    }

}
