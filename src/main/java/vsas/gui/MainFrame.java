package vsas.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import vsas.App;
import vsas.Avatar;

/**
 * The application's single window: a header bar showing who is logged in,
 * and a content area that shows one screen at a time (CardLayout).
 * The JFrame itself is only created when needed, so the rest can be tested headless.
 */
public class MainFrame implements ScreenHost {

    public static final String TITLE = "Virtual Scroll Access System";
    public static final String NOT_LOGGED_IN = "Not logged in";

    private final JLabel userLabel = new JLabel(NOT_LOGGED_IN);
    private Avatar headerAvatar;   // IMP-6: null when nobody is logged in
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel root = new JPanel(new BorderLayout());
    private JFrame window;

    public MainFrame() {
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.GRAY));
        header.add(userLabel);
        root.add(header, BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);
    }

    /** Shows the user in the header, using the same wording as A5's displayUserInfo. */
    public void setCurrentUser(String name, String userType) {
        setCurrentUser(name, userType, Avatar.DEFAULT);
    }

    /** IMP-6: Shows the user's avatar icon next to their name. */
    public void setCurrentUser(String name, String userType, Avatar avatar) {
        headerAvatar = avatar == null ? Avatar.DEFAULT : avatar;
        userLabel.setIcon(new AvatarIcon(headerAvatar));
        userLabel.setText(App.displayUserInfo(name, userType).replace("\n", "  |  "));
    }

    // A7: Reset header after logout
    public void clearCurrentUser() {
        headerAvatar = null;
        userLabel.setIcon(null);
        userLabel.setText(NOT_LOGGED_IN);
    }

    /** @return the avatar shown in the header, or null when nobody is logged in */
    public Avatar getHeaderAvatar() {
        return headerAvatar;
    }

    public String getHeaderText() {
        return userLabel.getText();
    }

    @Override
    public void addScreen(Screen screen) {
        content.add(screen.getPanel(), screen.getId());
    }

    @Override
    public void displayScreen(Screen screen) {
        cards.show(content, screen.getId());
    }

    /** Creates the window the first time it is asked for; later calls return the same one. */
    public JFrame getWindow() {
        if (window == null) {
            window = new JFrame(TITLE);
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setContentPane(root);
            window.setSize(800, 600);
            window.setLocationRelativeTo(null);
        }
        return window;
    }

    public void open() {
        getWindow().setVisible(true);
    }
}
