package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NavigatorTest {

    /** Records what the navigator asked it to do, instead of drawing anything. */
    private static class FakeHost implements ScreenHost {
        final List<String> added = new ArrayList<>();
        final List<String> displayed = new ArrayList<>();

        @Override
        public void addScreen(Screen screen) {
            added.add(screen.getId());
        }

        @Override
        public void displayScreen(Screen screen) {
            displayed.add(screen.getId());
        }
    }

    /** A screen that counts how many times it has been shown. */
    private static class FakeScreen implements Screen {
        private final String id;
        int timesShown;

        FakeScreen(String id) {
            this.id = id;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public JPanel getPanel() {
            return new JPanel();
        }

        @Override
        public void onShow() {
            timesShown++;
        }
    }

    private FakeHost host;
    private Navigator navigator;

    @BeforeEach
    void setUp() {
        host = new FakeHost();
        navigator = new Navigator(host);
    }

    @Test
    void noScreenIsCurrentAtStart() {
        assertNull(navigator.getCurrentScreenId());
    }

    @Test
    void registeringAddsScreenToHostWithoutShowingIt() {
        FakeScreen login = new FakeScreen("login");

        navigator.registerScreen(login);

        assertTrue(navigator.hasScreen("login"));
        assertEquals(List.of("login"), host.added);
        assertTrue(host.displayed.isEmpty());
        assertEquals(0, login.timesShown);
        assertNull(navigator.getCurrentScreenId());
    }

    @Test
    void showingDisplaysScreenAndCallsOnShow() {
        FakeScreen login = new FakeScreen("login");
        navigator.registerScreen(login);

        navigator.showScreen("login");

        assertEquals(List.of("login"), host.displayed);
        assertEquals(1, login.timesShown);
        assertEquals("login", navigator.getCurrentScreenId());
    }

    @Test
    void tracksCurrentScreenAcrossMoves() {
        FakeScreen login = new FakeScreen("login");
        FakeScreen upload = new FakeScreen("upload");
        navigator.registerScreen(login);
        navigator.registerScreen(upload);

        navigator.showScreen("login");
        navigator.showScreen("upload");
        assertEquals("upload", navigator.getCurrentScreenId());

        navigator.showScreen("login");
        assertEquals("login", navigator.getCurrentScreenId());
        assertEquals(List.of("login", "upload", "login"), host.displayed);
        assertEquals(2, login.timesShown);
        assertEquals(1, upload.timesShown);
    }

    @Test
    void unknownIdIsRejectedAndCurrentScreenIsKept() {
        navigator.registerScreen(new FakeScreen("login"));
        navigator.showScreen("login");

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> navigator.showScreen("nope"));
        assertEquals("No screen registered with ID: nope", e.getMessage());
        assertEquals("login", navigator.getCurrentScreenId());
        assertEquals(List.of("login"), host.displayed);
    }

    @Test
    void showingBeforeAnythingIsRegisteredIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> navigator.showScreen("login"));
        assertThrows(IllegalArgumentException.class, () -> navigator.showScreen(null));
        assertFalse(navigator.hasScreen("login"));
    }

    @Test
    void duplicateIdIsRejected() {
        FakeScreen first = new FakeScreen("login");
        navigator.registerScreen(first);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> navigator.registerScreen(new FakeScreen("login")));
        assertEquals("A screen is already registered with ID: login", e.getMessage());
        assertEquals(List.of("login"), host.added);

        navigator.showScreen("login");
        assertEquals(1, first.timesShown);   // the original screen is still the one used
    }

    @Test
    void rejectsNullScreenOrNullId() {
        assertThrows(NullPointerException.class, () -> navigator.registerScreen(null));
        assertThrows(NullPointerException.class, () -> navigator.registerScreen(new FakeScreen(null)));
        assertTrue(host.added.isEmpty());
    }

    @Test
    void constructorRejectsNullHost() {
        assertThrows(NullPointerException.class, () -> new Navigator(null));
    }
}
