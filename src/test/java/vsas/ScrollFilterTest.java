package vsas;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class ScrollFilterTest {

    private static final LocalDate OCT_12 = LocalDate.of(2026, 10, 12);
    private static final LocalDate OCT_20 = LocalDate.of(2026, 10, 20);

    private static final Scroll FIREBALL = scroll("S1", "Fireball", "U1", OCT_12);
    private static final Scroll FIRE_WALL = scroll("S2", "Wall of Fire", "U2", OCT_12);
    private static final Scroll ICE_LANCE = scroll("S3", "Ice Lance", "U1", OCT_20);
    private static final List<Scroll> ALL = List.of(FIREBALL, FIRE_WALL, ICE_LANCE);

    private static Scroll scroll(String id, String name, String uploaderId, LocalDate date) {
        return new Scroll(id, name, uploaderId, date, Path.of(id + ".txt"));
    }

    // --- each criterion alone ---

    @Test
    void byScrollId() {
        assertEquals(List.of(FIRE_WALL), new ScrollFilter("S2", null, null, null).apply(ALL));
    }

    @Test
    void byScrollIdIsExactNotPartial() {
        assertTrue(new ScrollFilter("S", null, null, null).apply(ALL).isEmpty());
    }

    @Test
    void byUploaderId() {
        assertEquals(List.of(FIREBALL, ICE_LANCE), new ScrollFilter(null, "U1", null, null).apply(ALL));
    }

    @Test
    void byUploaderIdIsExact() {
        assertTrue(new ScrollFilter(null, "U", null, null).apply(ALL).isEmpty());
        assertTrue(new ScrollFilter(null, "u1", null, null).apply(ALL).isEmpty());
    }

    @Test
    void byNameContains() {
        assertEquals(List.of(FIREBALL, FIRE_WALL), new ScrollFilter(null, null, "fire", null).apply(ALL));
    }

    @Test
    void byUploadDate() {
        assertEquals(List.of(ICE_LANCE), new ScrollFilter(null, null, null, OCT_20).apply(ALL));
    }

    // --- case-insensitivity ---

    @Test
    void scrollIdIgnoresCase() {
        assertEquals(List.of(FIREBALL), new ScrollFilter("s1", null, null, null).apply(ALL));
    }

    @Test
    void nameIgnoresCase() {
        assertEquals(List.of(ICE_LANCE), new ScrollFilter(null, null, "ICE lAnCe", null).apply(ALL));
    }

    // --- combinations: every filled criterion must match ---

    @Test
    void uploaderAndDateTogether() {
        assertEquals(List.of(FIREBALL), new ScrollFilter(null, "U1", null, OCT_12).apply(ALL));
    }

    @Test
    void nameAndUploaderTogether() {
        assertEquals(List.of(FIRE_WALL), new ScrollFilter(null, "U2", "fire", null).apply(ALL));
    }

    @Test
    void allFourCriteriaTogether() {
        assertEquals(List.of(FIREBALL), new ScrollFilter("S1", "U1", "ball", OCT_12).apply(ALL));
    }

    @Test
    void conflictingCriteriaMatchNothing() {
        assertTrue(new ScrollFilter("S1", "U2", null, null).apply(ALL).isEmpty());
    }

    // --- no matches ---

    @Test
    void noMatchesGivesEmptyList() {
        assertTrue(new ScrollFilter(null, null, "lightning", null).apply(ALL).isEmpty());
        assertTrue(new ScrollFilter(null, null, null, LocalDate.of(2020, 1, 1)).apply(ALL).isEmpty());
    }

    @Test
    void emptyListStaysEmpty() {
        assertTrue(new ScrollFilter("S1", null, null, null).apply(List.of()).isEmpty());
    }

    // --- clearing / no criteria ---

    @Test
    void emptyFilterMatchesEverything() {
        assertTrue(ScrollFilter.none().isEmpty());
        assertEquals(ALL, ScrollFilter.none().apply(ALL));
    }

    @Test
    void blankCriteriaAreIgnored() {
        ScrollFilter blank = new ScrollFilter("  ", "", null, null);

        assertTrue(blank.isEmpty());
        assertEquals(ALL, blank.apply(ALL));
    }

    @Test
    void anyCriterionMakesFilterNonEmpty() {
        assertFalse(new ScrollFilter("S1", null, null, null).isEmpty());
        assertFalse(new ScrollFilter(null, "U1", null, null).isEmpty());
        assertFalse(new ScrollFilter(null, null, "x", null).isEmpty());
        assertFalse(new ScrollFilter(null, null, null, OCT_12).isEmpty());
    }

    @Test
    void spacesAroundCriteriaAreTrimmed() {
        assertEquals(List.of(FIREBALL), new ScrollFilter(" S1 ", " U1 ", " ball ", null).apply(ALL));
    }

    // --- building from text fields ---

    @Test
    void fromTextParsesDate() {
        assertEquals(List.of(ICE_LANCE), ScrollFilter.fromText("", "", "", " 2026-10-20 ").apply(ALL));
    }

    @Test
    void fromTextWithAllBlankIsEmpty() {
        assertTrue(ScrollFilter.fromText("", " ", null, "").isEmpty());
    }

    @Test
    void fromTextRejectsBadDate() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ScrollFilter.fromText("", "", "", "12/10/2026"));

        assertEquals(ScrollFilter.DATE_FORMAT_MESSAGE, e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> ScrollFilter.fromText("", "", "", "2026-13-01"));
    }

    @Test
    void matchesWorksOnSingleScroll() {
        ScrollFilter filter = new ScrollFilter(null, "U1", "fire", null);

        assertTrue(filter.matches(FIREBALL));
        assertFalse(filter.matches(FIRE_WALL));
        assertFalse(filter.matches(ICE_LANCE));
    }

    @Test
    void fromTextRejectsInvalidCalendarDate() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> ScrollFilter.fromText("", "", "", "2026-02-30")
        );

        assertEquals(ScrollFilter.DATE_FORMAT_MESSAGE, e.getMessage());
    }
}
