package vsas.gui;

/**
 * Whatever actually displays screens (the main window in the real app).
 * Keeps {@link Navigator} free of Swing windows so it can be unit tested.
 */
public interface ScreenHost {

    void addScreen(Screen screen);

    void displayScreen(Screen screen);
}
