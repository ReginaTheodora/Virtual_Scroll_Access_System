package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import javax.swing.JFrame;
import javax.swing.JPanel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MainFrameTest {

    private static Screen screen(String id, JPanel panel) {
        return new Screen() {
            @Override
            public String getId() {
                return id;
            }

            @Override
            public JPanel getPanel() {
                return panel;
            }

            @Override
            public void onShow() {
            }
        };
    }

    private MainFrame mainFrame;

    @BeforeEach
    void setUp() {
        mainFrame = new MainFrame();
    }

    // --- headless-safe: no window is created ---

    @Test
    void headerSaysNotLoggedInAtStart() {
        assertEquals(MainFrame.NOT_LOGGED_IN, mainFrame.getHeaderText());
    }

    @Test
    void headerShowsUserNameAndType() {
        mainFrame.setCurrentUser("Regina", "Admin");

        assertEquals("Welcome, Regina!  |  User Type: Admin", mainFrame.getHeaderText());
    }

    @Test
    void showsOnlyTheChosenScreen() {
        JPanel loginPanel = new JPanel();
        JPanel uploadPanel = new JPanel();
        Screen login = screen("login", loginPanel);
        Screen upload = screen("upload", uploadPanel);
        mainFrame.addScreen(login);
        mainFrame.addScreen(upload);

        mainFrame.displayScreen(upload);
        assertTrue(uploadPanel.isVisible());
        assertFalse(loginPanel.isVisible());

        mainFrame.displayScreen(login);
        assertTrue(loginPanel.isVisible());
        assertFalse(uploadPanel.isVisible());
    }

    @Test
    void worksWithNavigator() {
        JPanel loginPanel = new JPanel();
        JPanel uploadPanel = new JPanel();
        Navigator navigator = new Navigator(mainFrame);
        navigator.registerScreen(screen("login", loginPanel));
        navigator.registerScreen(screen("upload", uploadPanel));

        navigator.showScreen("upload");

        assertTrue(uploadPanel.isVisible());
        assertFalse(loginPanel.isVisible());
    }

    // --- need a display: skipped on headless machines such as Jenkins ---

    @Test
    void windowIsCreatedOnceAndNotShownUntilOpened() {
        assumeFalse(GraphicsEnvironment.isHeadless());

        JFrame window = mainFrame.getWindow();
        try {
            assertEquals(MainFrame.TITLE, window.getTitle());
            assertEquals(JFrame.EXIT_ON_CLOSE, window.getDefaultCloseOperation());
            assertSame(window, mainFrame.getWindow());
            assertFalse(window.isVisible());
        } finally {
            window.dispose();
        }
    }
    @Test
    void openShowsWindow() {
        assumeFalse(GraphicsEnvironment.isHeadless());

        MainFrame frame = new MainFrame();

        try {
            frame.open();

            assertTrue(frame.getWindow().isVisible());
        } finally {
            frame.getWindow().dispose();
        }
    }
    @Test
    void getWindowReturnsSameWindow() {
        assumeFalse(GraphicsEnvironment.isHeadless());

        MainFrame frame = new MainFrame();

        JFrame first = frame.getWindow();
        JFrame second = frame.getWindow();

        try {
            assertSame(first, second);
        } finally {
            first.dispose();
        }
    }
}
