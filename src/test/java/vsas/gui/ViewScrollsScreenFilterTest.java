package vsas.gui;

import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JTextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import vsas.Scroll;
import vsas.ScrollFilter;
import vsas.ScrollManager;

/** D3: the filter bar on the View Scrolls screen. No window or dialog is opened. */
class ViewScrollsScreenFilterTest {

    private ScrollManager scrolls;
    private ViewScrollsScreen screen;

    @BeforeEach
    void setUp() {
        scrolls = new ScrollManager();
        scrolls.addScroll(scroll("S1", "Fireball", "U1", LocalDate.of(2026, 10, 12)));
        scrolls.addScroll(scroll("S2", "Wall of Fire", "U2", LocalDate.of(2026, 10, 12)));
        scrolls.addScroll(scroll("S3", "Ice Lance", "U1", LocalDate.of(2026, 10, 20)));
        screen = new ViewScrollsScreen(new Navigator(new MainFrame()), scrolls);
        screen.onShow();
    }

    private static Scroll scroll(String id, String name, String uploaderId, LocalDate date) {
        return new Scroll(id, name, uploaderId, date, Path.of(id + ".txt"));
    }

    private void assertShown(String... names) {
        String displayed = screen.getDisplayedScrolls();
        for (String name : new String[] {"Fireball", "Wall of Fire", "Ice Lance"}) {
            boolean expected = List.of(names).contains(name);
            assertEquals(expected, displayed.contains(name), name + " in:\n" + displayed);
        }
    }

    /** Finds a component on the screen, e.g. the "Apply" button, searching nested panels. */
    private static <T extends Component> T find(Container parent, Class<T> type, int index) {
        List<T> found = new ArrayList<>();
        collect(parent, type, found);
        return found.get(index);
    }

    private static <T extends Component> void collect(Container parent, Class<T> type, List<T> found) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            if (child instanceof Container container) {
                collect(container, type, found);
            }
        }
    }

    private JButton button(String text) {
        for (int i = 0; ; i++) {
            JButton button = find(screen.getPanel(), JButton.class, i);
            if (button.getText().equals(text)) {
                return button;
            }
        }
    }

    @Test
    void applyButtonEnterKeyAndClearButtonAreWiredUp() {
        JTextField uploaderField = find(screen.getPanel(), JTextField.class, 1);   // Scroll ID, Uploader ID, Name, Date

        uploaderField.setText("U2");
        button("Apply").doClick();
        assertShown("Wall of Fire");

        uploaderField.setText("U1");
        uploaderField.postActionEvent();   // same as pressing Enter in the box
        assertShown("Fireball", "Ice Lance");

        button("Clear").doClick();
        assertEquals("", uploaderField.getText());
        assertShown("Fireball", "Wall of Fire", "Ice Lance");
    }

    @Test
    void showsEverythingWithNoFilters() {
        assertShown("Fireball", "Wall of Fire", "Ice Lance");
    }

    @Test
    void filtersByScrollId() {
        screen.setFilters("s2", "", "", "");

        assertShown("Wall of Fire");
    }

    @Test
    void filtersByUploaderId() {
        screen.setFilters("", "U1", "", "");

        assertShown("Fireball", "Ice Lance");
    }

    @Test
    void filtersByName() {
        screen.setFilters("", "", "FIRE", "");

        assertShown("Fireball", "Wall of Fire");
    }

    @Test
    void filtersByUploadDate() {
        screen.setFilters("", "", "", "2026-10-20");

        assertShown("Ice Lance");
    }

    @Test
    void combinesCriteria() {
        screen.setFilters("", "U1", "", "2026-10-12");

        assertShown("Fireball");
    }

    @Test
    void badDateShowsFormatMessage() {
        screen.setFilters("", "", "", "12/10/2026");

        assertEquals(
                ScrollFilter.DATE_FORMAT_MESSAGE + ".",
                screen.getDisplayedScrolls()
        );
    }

    @Test
    void clearShowsAllScrollsAgain() {
        screen.setFilters("S1", "U1", "ball", "2026-10-12");
        assertShown("Fireball");

        screen.clearFilters();

        assertShown("Fireball", "Wall of Fire", "Ice Lance");
    }

    @Test
    void filterStaysAppliedWhenScreenRefreshes() {
        screen.setFilters("", "U2", "", "");

        screen.onShow();

        assertShown("Wall of Fire");
    }

    @Test
    void emptyStoreStillSaysNoScrollsAvailable() {
        ViewScrollsScreen empty = new ViewScrollsScreen(new Navigator(new MainFrame()), new ScrollManager());

        empty.clearFilters();

        assertEquals("No scrolls available.", empty.getDisplayedScrolls());
        assertFalse(empty.getDisplayedScrolls().contains("matching"));
    }
}
