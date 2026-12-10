
package vsas.gui;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import vsas.App;

/**
 * Main menu screen for the Virtual Scroll Access System.
 */
public class WelcomeScreen implements Screen {

    public static final String ID = "welcome";

    private final JPanel panel =
            new JPanel(new BorderLayout());

    private final JLabel greeting =
            new JLabel(
                    App.getGreeting(),
                    SwingConstants.CENTER
            );

    // IMP-5: Messages shown under the menu
    public static final String LOGGED_OUT_MESSAGE = "You have been logged out.";
    public static final String REGISTER_UNAVAILABLE = "Registration is not available right now.";
    public static final String LOGIN_UNAVAILABLE = "Login is not available right now.";
    public static final String BROWSE_UNAVAILABLE = "Browsing scrolls is not available right now.";

    private final JLabel messageLabel =
            new JLabel(" ", SwingConstants.CENTER);

    private final Navigator navigator;
    private final Runnable exitAction;

    public WelcomeScreen(Navigator navigator) {
        this(
                navigator,
                () -> System.exit(0)
        );
    }

    WelcomeScreen(
            Navigator navigator,
            Runnable exitAction) {

        this.navigator = navigator;
        this.exitAction = exitAction;

        greeting.setFont(
                greeting.getFont()
                        .deriveFont(
                                Font.BOLD,
                                20f
                        )
        );

        JPanel menuPanel =
                new JPanel(
                        new GridLayout(
                                4,
                                1,
                                10,
                                10
                        )
                );

        JButton registerButton =
                new JButton("Register");

        JButton loginButton =
                new JButton("Login");

        JButton guestButton =
                new JButton("Continue as Guest");

        JButton exitButton =
                new JButton("Exit");

        // =========================
        // E2: Registration Navigation
        // =========================
        registerButton.addActionListener(e -> {
            if (navigator.hasScreen("register")) {
                navigator.showScreen("register");
            } else {
                showMessage(REGISTER_UNAVAILABLE);   // IMP-5: say why nothing happened
            }
        });

        // =========================
        // E2: Login Navigation
        // =========================
        loginButton.addActionListener(e -> {
            if (navigator.hasScreen("login")) {
                navigator.showScreen("login");
            } else {
                showMessage(LOGIN_UNAVAILABLE);   // IMP-5
            }
        });

        // =========================
        // A6: Guest Access
        // =========================
        // Allow users to browse available scrolls
        // without registering or logging in.
        guestButton.addActionListener(e -> {
            if (navigator.hasScreen(ViewScrollsScreen.ID)) {
                navigator.showScreen(ViewScrollsScreen.ID);
            } else {
                showMessage(BROWSE_UNAVAILABLE);   // IMP-5
            }
        });

        // =========================
        // E2: Exit Application
        // =========================
        exitButton.addActionListener(e ->
                exitAction.run()
        );

        menuPanel.add(registerButton);
        menuPanel.add(loginButton);
        menuPanel.add(guestButton);
        menuPanel.add(exitButton);

        panel.add(
                greeting,
                BorderLayout.NORTH
        );

        panel.add(
                menuPanel,
                BorderLayout.CENTER
        );

        // IMP-5: Status line under the menu
        panel.add(
                messageLabel,
                BorderLayout.SOUTH
        );
    }

    /** IMP-5: Show a message under the menu until the screen is shown again. */
    public void showMessage(String message) {
        messageLabel.setText(message == null || message.isBlank() ? " " : message);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public JPanel getPanel() {
        return panel;
    }

    @Override
    public void onShow() {
        // IMP-5: Old messages don't linger when coming back to this screen
        messageLabel.setText(" ");
    }

    String getMessage() {
        return messageLabel.getText().trim();
    }

    String getGreetingText() {
        return greeting.getText();
    }
}
