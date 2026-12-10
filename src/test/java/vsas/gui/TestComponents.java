package vsas.gui;

import java.awt.Component;
import java.awt.Container;
import javax.swing.JButton;

/** Test helper: finds a button by its text anywhere inside a screen's panels. */
final class TestComponents {

    private TestComponents() {
    }

    static JButton button(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JButton button && text.equals(button.getText())) {
                return button;
            }
            if (child instanceof Container container) {
                JButton found = button(container, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
