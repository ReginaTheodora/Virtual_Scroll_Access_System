package vsas.gui;

import java.awt.Component;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;

import vsas.Avatar;

/**
 * The avatar drop-down used on Register and My Profile (IMP-6):
 * every choice is shown with its icon and name, and Default is selected.
 */
final class AvatarChooser {

    private AvatarChooser() {
    }

    static JComboBox<Avatar> create() {
        JComboBox<Avatar> chooser = new JComboBox<>(Avatar.values());
        chooser.setSelectedItem(Avatar.DEFAULT);
        chooser.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean selected, boolean focused) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof Avatar avatar) {
                    label.setIcon(new AvatarIcon(avatar));
                    label.setText(avatar.getDisplayName());
                }
                return label;
            }
        });
        return chooser;
    }

    /** @return the chosen avatar, or Default if somehow nothing is selected */
    static Avatar selected(JComboBox<Avatar> chooser) {
        Object item = chooser.getSelectedItem();
        return item instanceof Avatar avatar ? avatar : Avatar.DEFAULT;
    }
}
