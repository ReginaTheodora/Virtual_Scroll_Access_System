package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.junit.jupiter.api.Test;
import vsas.ScrollManager;

class WelcomeScreenTest {

    @Test
    void screenHasCorrectId() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen screen =
                new WelcomeScreen(navigator);

        assertEquals(
                WelcomeScreen.ID,
                screen.getId()
        );
    }

    @Test
    void screenReturnsPanel() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen screen =
                new WelcomeScreen(navigator);

        assertNotNull(
                screen.getPanel()
        );
    }

    @Test
    void greetingIsDisplayed() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen screen =
                new WelcomeScreen(navigator);

        assertNotNull(
                screen.getGreetingText()
        );

        assertTrue(
                !screen.getGreetingText().isBlank()
        );
    }

    @Test
    void onShowCanBeCalled() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen screen =
                new WelcomeScreen(navigator);

        screen.onShow();
    }

    @Test
    void registerButtonNavigatesToRegisterScreen() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen welcome =
                new WelcomeScreen(
                        navigator,
                        () -> {
                        }
                );

        Screen register =
                new SimpleTestScreen("register");

        navigator.registerScreen(welcome);
        navigator.registerScreen(register);

        navigator.showScreen(
                WelcomeScreen.ID
        );

        findButton(
                welcome,
                "Register"
        ).doClick();

        assertEquals(
                "register",
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void loginButtonNavigatesToLoginScreen() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen welcome =
                new WelcomeScreen(
                        navigator,
                        () -> {
                        }
                );

        Screen login =
                new SimpleTestScreen("login");

        navigator.registerScreen(welcome);
        navigator.registerScreen(login);

        navigator.showScreen(
                WelcomeScreen.ID
        );

        findButton(
                welcome,
                "Login"
        ).doClick();

        assertEquals(
                "login",
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void guestButtonNavigatesToViewScrollsScreen() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen welcome =
                new WelcomeScreen(
                        navigator,
                        () -> {
                        }
                );

        ViewScrollsScreen viewScrolls =
                new ViewScrollsScreen(navigator, new ScrollManager());

        navigator.registerScreen(welcome);
        navigator.registerScreen(viewScrolls);

        navigator.showScreen(
                WelcomeScreen.ID
        );

        findButton(
                welcome,
                "Continue as Guest"
        ).doClick();

        assertEquals(
                ViewScrollsScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void registerButtonDoesNothingWhenScreenMissing() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen welcome =
                new WelcomeScreen(
                        navigator,
                        () -> {
                        }
                );

        navigator.registerScreen(welcome);

        navigator.showScreen(
                WelcomeScreen.ID
        );

        findButton(
                welcome,
                "Register"
        ).doClick();

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void loginButtonDoesNothingWhenScreenMissing() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen welcome =
                new WelcomeScreen(
                        navigator,
                        () -> {
                        }
                );

        navigator.registerScreen(welcome);

        navigator.showScreen(
                WelcomeScreen.ID
        );

        findButton(
                welcome,
                "Login"
        ).doClick();

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void guestButtonDoesNothingWhenScreenMissing() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        WelcomeScreen welcome =
                new WelcomeScreen(
                        navigator,
                        () -> {
                        }
                );

        navigator.registerScreen(welcome);

        navigator.showScreen(
                WelcomeScreen.ID
        );

        findButton(
                welcome,
                "Continue as Guest"
        ).doClick();

        assertEquals(
                WelcomeScreen.ID,
                navigator.getCurrentScreenId()
        );
    }

    @Test
    void exitButtonRunsExitAction() {
        MainFrame frame = new MainFrame();
        Navigator navigator = new Navigator(frame);

        AtomicBoolean exitCalled =
                new AtomicBoolean(false);

        WelcomeScreen welcome =
                new WelcomeScreen(
                        navigator,
                        () -> exitCalled.set(true)
                );

        findButton(
                welcome,
                "Exit"
        ).doClick();

        assertTrue(
                exitCalled.get()
        );
    }

    private JButton findButton(
            WelcomeScreen screen,
            String text) {

        return findButton(
                screen.getPanel(),
                text
        );
    }

    private JButton findButton(
            Container container,
            String text) {

        for (Component component :
                container.getComponents()) {

            if (component instanceof JButton) {
                JButton button =
                        (JButton) component;

                if (button.getText()
                        .equals(text)) {

                    return button;
                }
            }

            if (component instanceof Container) {
                JButton result =
                        findButton(
                                (Container) component,
                                text
                        );

                if (result != null) {
                    return result;
                }
            }
        }

        return null;
    }

    private static class SimpleTestScreen
            implements Screen {

        private final String id;

        private final JPanel panel =
                new JPanel();

        SimpleTestScreen(String id) {
            this.id = id;
        }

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
    }
}