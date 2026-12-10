package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Component;
import java.awt.Container;
import javax.swing.JButton;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import vsas.ScrollManager;

/** IMP-5: the Welcome screen explains itself instead of silently doing nothing. Headless. */
class WelcomeScreenMessagesTest {

    private Navigator navigator;
    private WelcomeScreen welcome;

    @BeforeEach
    void setUp() {
        navigator = new Navigator(new MainFrame());
        welcome = new WelcomeScreen(navigator, () -> { });   // no real exit in tests
        navigator.registerScreen(welcome);
        navigator.showScreen(WelcomeScreen.ID);
    }

    private JButton button(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton b && text.equals(b.getText())) {
                return b;
            }
            if (child instanceof Container c) {
                JButton found = button(c, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Test
    void startsWithNoMessage() {
        assertEquals("", welcome.getMessage());
    }

    @Test
    void unavailableRegisterExplainsWhy() {
        button(welcome.getPanel(), "Register").doClick();

        assertEquals(WelcomeScreen.REGISTER_UNAVAILABLE, welcome.getMessage());
        assertEquals(WelcomeScreen.ID, navigator.getCurrentScreenId());
    }

    @Test
    void unavailableLoginExplainsWhy() {
        button(welcome.getPanel(), "Login").doClick();

        assertEquals(WelcomeScreen.LOGIN_UNAVAILABLE, welcome.getMessage());
    }

    @Test
    void unavailableGuestBrowsingExplainsWhy() {
        button(welcome.getPanel(), "Continue as Guest").doClick();

        assertEquals(WelcomeScreen.BROWSE_UNAVAILABLE, welcome.getMessage());
    }

    @Test
    void availableScreensStillOpen() {
        navigator.registerScreen(new ViewScrollsScreen(navigator, new ScrollManager()));

        button(welcome.getPanel(), "Continue as Guest").doClick();

        assertEquals(ViewScrollsScreen.ID, navigator.getCurrentScreenId());
    }

    @Test
    void messageIsClearedWhenTheScreenIsShownAgain() {
        welcome.showMessage(WelcomeScreen.LOGGED_OUT_MESSAGE);
        assertEquals(WelcomeScreen.LOGGED_OUT_MESSAGE, welcome.getMessage());

        welcome.onShow();

        assertEquals("", welcome.getMessage());
    }

    @Test
    void blankOrNullMessagesShowNothing() {
        welcome.showMessage("Something");
        welcome.showMessage(null);
        assertEquals("", welcome.getMessage());

        welcome.showMessage("   ");
        assertEquals("", welcome.getMessage());
    }

    @Test
    void messagesAreAsAgreed() {
        assertEquals("You have been logged out.", WelcomeScreen.LOGGED_OUT_MESSAGE);
        assertEquals("Registration is not available right now.", WelcomeScreen.REGISTER_UNAVAILABLE);
        assertEquals("Login is not available right now.", WelcomeScreen.LOGIN_UNAVAILABLE);
    }
}
