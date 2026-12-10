package vsas.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import org.junit.jupiter.api.Test;
import vsas.Avatar;

/** IMP-6: icons are drawn in code; we paint them into an in-memory image (works headless). */
class AvatarIconTest {

    private static final int SIZE = 20;

    private static BufferedImage paint(Avatar avatar) {
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        new AvatarIcon(avatar, SIZE).paintIcon(null, g, 0, 0);
        g.dispose();
        return image;
    }

    private static int rgb(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    private static boolean transparent(BufferedImage image, int x, int y) {
        return (image.getRGB(x, y) >>> 24) == 0;
    }

    @Test
    void everyAvatarIsDrawnInItsOwnColour() {
        for (Avatar avatar : Avatar.values()) {
            assertEquals(avatar.getRgb(), rgb(paint(avatar), SIZE / 2, SIZE / 2 + 2), avatar.name());
        }
    }

    @Test
    void shapesDifferAtTheCorners() {
        assertEquals(Avatar.GREEN_SQUARE.getRgb(), rgb(paint(Avatar.GREEN_SQUARE), 0, 0));   // square fills corners
        assertEquals(true, transparent(paint(Avatar.BLUE_CIRCLE), 0, 0));                   // circle doesn't
        assertEquals(true, transparent(paint(Avatar.PURPLE_DIAMOND), 0, 0));
        assertEquals(true, transparent(paint(Avatar.ORANGE_TRIANGLE), 0, 0));               // triangle's top corners empty
        assertEquals(Avatar.ORANGE_TRIANGLE.getRgb(), rgb(paint(Avatar.ORANGE_TRIANGLE), 1, SIZE - 1));
    }

    @Test
    void reportsItsSize() {
        AvatarIcon icon = new AvatarIcon(Avatar.DEFAULT);

        assertEquals(AvatarIcon.DEFAULT_SIZE, icon.getIconWidth());
        assertEquals(AvatarIcon.DEFAULT_SIZE, icon.getIconHeight());
        assertEquals(Avatar.DEFAULT, icon.getAvatar());
    }

    @Test
    void rejectsBadArguments() {
        assertThrows(NullPointerException.class, () -> new AvatarIcon(null));
        assertThrows(IllegalArgumentException.class, () -> new AvatarIcon(Avatar.DEFAULT, 0));
    }

    @Test
    void chooserOffersAllAvatarsWithDefaultSelected() {
        JComboBox<Avatar> chooser = AvatarChooser.create();

        assertEquals(Avatar.values().length, chooser.getItemCount());
        assertEquals(Avatar.DEFAULT, AvatarChooser.selected(chooser));
    }

    @Test
    void chooserShowsEachChoiceWithIconAndName() {
        JComboBox<Avatar> chooser = AvatarChooser.create();

        JLabel shown = (JLabel) chooser.getRenderer().getListCellRendererComponent(
                new JList<>(), Avatar.ORANGE_TRIANGLE, 3, false, false);

        assertEquals("Orange triangle", shown.getText());
        assertEquals(Avatar.ORANGE_TRIANGLE, ((AvatarIcon) shown.getIcon()).getAvatar());
    }

    @Test
    void chooserFallsBackToDefaultWithNoSelection() {
        JComboBox<Avatar> chooser = AvatarChooser.create();
        chooser.setSelectedItem(null);

        assertSame(Avatar.DEFAULT, AvatarChooser.selected(chooser));
    }
}
