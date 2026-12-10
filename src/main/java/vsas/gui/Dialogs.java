package vsas.gui;

import java.awt.Component;
import java.nio.file.Path;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

/**
 * The pop-ups a screen uses to ask, confirm and inform.
 * Screens use {@link #SWING}; tests pass a fake that answers instantly,
 * so they never block on a real dialog and run headless.
 */
public interface Dialogs {

    /** @return the typed text, or null if cancelled */
    String askText(Component parent, String message);

    /** @return true if the user chose Yes */
    boolean confirm(Component parent, String message);

    void showMessage(Component parent, String message);


    /**
     * IMP-10: asks the user to pick one of several buttons.
     * @return the index of the chosen option, or -1 if the window was closed
     */
    default int chooseOption(Component parent, String message, String[] options) {
        return JOptionPane.showOptionDialog(parent, message, "Choose",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);
    }

    /**
     * IMP-10: asks the user to pick a file.
     * @return the chosen file, or null if cancelled
     */
    default Path chooseFile(Component parent, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        return chooser.getSelectedFile().toPath();
    }

    /** The real Swing pop-ups. */
    Dialogs SWING = new Dialogs() {
        @Override
        public String askText(Component parent, String message) {
            return JOptionPane.showInputDialog(parent, message);
        }

        @Override
        public boolean confirm(Component parent, String message) {
            return JOptionPane.showConfirmDialog(parent, message, "Confirm", JOptionPane.YES_NO_OPTION)
                    == JOptionPane.YES_OPTION;
        }

        @Override
        public void showMessage(Component parent, String message) {
            JOptionPane.showMessageDialog(parent, message);
        }
    
    };
}
