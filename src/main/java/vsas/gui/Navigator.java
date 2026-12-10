package vsas.gui;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The only way to move between screens. Screens are registered once by ID,
 * then shown by ID; no screen ever opens its own window.
 */
public class Navigator {

    private final ScreenHost host;
    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private String currentScreenId;

    public Navigator(ScreenHost host) {
        this.host = Objects.requireNonNull(host, "host");
    }

    public void registerScreen(Screen screen) {
        Objects.requireNonNull(screen, "screen");
        String id = Objects.requireNonNull(screen.getId(), "screen ID");
        if (screens.containsKey(id)) {
            throw new IllegalArgumentException("A screen is already registered with ID: " + id);
        }
        screens.put(id, screen);
        host.addScreen(screen);
    }

    public void showScreen(String id) {
        Screen screen = screens.get(id);
        if (screen == null) {
            throw new IllegalArgumentException("No screen registered with ID: " + id);
        }
        host.displayScreen(screen);
        currentScreenId = id;
        screen.onShow();
    }

    /** @return the ID of the screen on display, or null before any is shown */
    public String getCurrentScreenId() {
        return currentScreenId;
    }

    public boolean hasScreen(String id) {
        return screens.containsKey(id);
    }
}
